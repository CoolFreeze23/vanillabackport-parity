package com.coolfreeze23.vbparity.rdata.mixin;

import com.coolfreeze23.vbparity.rdata.NativePredicateExtras;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.Dynamic;
import com.mojang.serialization.DynamicOps;
import java.util.Map;
import net.minecraft.advancements.critereon.BlockPredicate;
import net.minecraft.advancements.critereon.ItemSubPredicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentPredicate;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * DATA-A07 (5): native block predicates also hold {@code components} (exact) and {@code predicates} (partial)
 * matchers, tested against the block entity's components in {@code matches(level, pos)}; no block entity fails them, as
 * native {@code matchesComponents}. 1.21.1 dropped the keys, so they always passed.
 */
@Mixin(BlockPredicate.class)
public abstract class BlockPredicateComponentsMixin {
    @ModifyExpressionValue(method = "<clinit>", at = @At(value = "INVOKE",
        target = "Lcom/mojang/serialization/codecs/RecordCodecBuilder;create(Ljava/util/function/Function;)Lcom/mojang/serialization/Codec;"))
    private static Codec<BlockPredicate> vbp$components(Codec<BlockPredicate> base) {
        Codec<Map<ItemSubPredicate.Type<?>, ItemSubPredicate>> partialCodec = NativePredicateExtras.subPredicates(ItemSubPredicate.CODEC);
        return new Codec<>() {
            @Override
            public <T> DataResult<Pair<BlockPredicate, T>> decode(DynamicOps<T> ops, T input) {
                Dynamic<T> dynamic = new Dynamic<>(ops, input);
                var components = dynamic.get("components").result();
                var predicates = dynamic.get("predicates").result();
                if (components.isEmpty() && predicates.isEmpty()) {
                    return base.decode(ops, input);
                }
                DataResult<DataComponentPredicate> exact = components.map(c -> DataComponentPredicate.CODEC.parse(c))
                    .orElse(DataResult.success(DataComponentPredicate.EMPTY));
                DataResult<Map<ItemSubPredicate.Type<?>, ItemSubPredicate>> partial = predicates.map(p -> partialCodec.parse(p))
                    .orElse(DataResult.success(Map.of()));
                return base.decode(ops, input).flatMap(pair -> exact.flatMap(e -> partial.map(p -> {
                    NativePredicateExtras.BLOCK.put(pair.getFirst(), new NativePredicateExtras.BlockComponents(e, p));
                    return pair;
                })));
            }

            @Override
            public <T> DataResult<T> encode(BlockPredicate input, DynamicOps<T> ops, T prefix) {
                return base.encode(input, ops, prefix);
            }
        };
    }

    @ModifyReturnValue(method = "matches(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;)Z", at = @At("RETURN"))
    private boolean vbp$matchComponents(boolean matched, @Local(argsOnly = true) ServerLevel level, @Local(argsOnly = true) BlockPos pos) {
        NativePredicateExtras.BlockComponents extra = NativePredicateExtras.BLOCK.get(this);
        if (!matched || extra == null) {
            return matched;
        }
        BlockEntity blockEntity = level.getBlockEntity(pos);
        return blockEntity != null && extra.test(blockEntity.collectComponents());
    }
}
