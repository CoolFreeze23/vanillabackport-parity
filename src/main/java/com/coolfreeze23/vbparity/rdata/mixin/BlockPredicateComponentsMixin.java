package com.coolfreeze23.vbparity.rdata.mixin;

import com.coolfreeze23.vbparity.rdata.BlockPredicateComponentsCodec;
import com.coolfreeze23.vbparity.rdata.NativePredicateExtras;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.serialization.Codec;
import net.minecraft.advancements.critereon.BlockPredicate;
import net.minecraft.core.BlockPos;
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
        return new BlockPredicateComponentsCodec(base);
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
