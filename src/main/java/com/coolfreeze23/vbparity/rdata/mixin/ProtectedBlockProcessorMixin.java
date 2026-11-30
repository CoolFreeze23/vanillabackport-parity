package com.coolfreeze23.vbparity.rdata.mixin;

import com.coolfreeze23.vbparity.rdata.NativeLootFields;
import com.google.common.collect.MapMaker;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.MapLike;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
import net.minecraft.core.RegistryCodecs;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.structure.templatesystem.ProtectedBlockProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * DATA-S04 (2): native {@code protected_blocks} {@code value} is a block holder set (a tag, one id or a list). A tag
 * string decodes as 1.21.1; an id or list is kept next to the processor and tested by {@code processBlock}
 * (a protected block is kept: the template block is dropped).
 */
@Mixin(ProtectedBlockProcessor.class)
public abstract class ProtectedBlockProcessorMixin {
    @Unique
    private static final Map<Object, HolderSet<Block>> VBP$SETS = new MapMaker().weakKeys().makeMap();

    @ModifyExpressionValue(method = "<clinit>", at = @At(value = "INVOKE",
        target = "Lcom/mojang/serialization/Codec;fieldOf(Ljava/lang/String;)Lcom/mojang/serialization/MapCodec;"))
    private static MapCodec<ProtectedBlockProcessor> vbp$holderSet(MapCodec<ProtectedBlockProcessor> codec) {
        return NativeLootFields.wrap(codec, "value holder set", new NativeLootFields.Decoder<>() {
            @Override
            public <T> DataResult<ProtectedBlockProcessor> decode(DynamicOps<T> ops, MapLike<T> input, MapCodec<ProtectedBlockProcessor> inner) {
                T value = input.get("value");
                Optional<String> asString = value == null ? Optional.empty() : ops.getStringValue(value).result();
                if (value == null || asString.isPresent() && asString.get().startsWith("#")) {
                    return inner.decode(ops, input);
                }
                return RegistryCodecs.homogeneousList(Registries.BLOCK).parse(ops, value).flatMap(set -> inner
                    .decode(ops, NativeLootFields.with(ops, input, "value", ops.createString("#minecraft:features_cannot_replace")))
                    .map(processor -> {
                        VBP$SETS.put(processor, set);
                        return processor;
                    }));
            }
        });
    }

    @Inject(method = "processBlock", at = @At("HEAD"), cancellable = true)
    private void vbp$nativeSet(LevelReader level, BlockPos offset, BlockPos pos, StructureTemplate.StructureBlockInfo blockInfo,
                               StructureTemplate.StructureBlockInfo relativeBlockInfo, StructurePlaceSettings settings,
                               CallbackInfoReturnable<StructureTemplate.StructureBlockInfo> cir) {
        HolderSet<Block> set = VBP$SETS.get(this);
        if (set != null) {
            cir.setReturnValue(level.getBlockState(relativeBlockInfo.pos()).is(set) ? null : relativeBlockInfo);
        }
    }
}
