package com.coolfreeze23.vbparity.rdata.mixin;

import com.coolfreeze23.vbparity.rdata.ProtectedBlocksHolderSetDecoder;
import com.coolfreeze23.vbparity.rdata.NativeLootFields;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.structure.templatesystem.ProtectedBlockProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import org.spongepowered.asm.mixin.Mixin;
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
    @ModifyExpressionValue(method = "<clinit>", at = @At(value = "INVOKE",
        target = "Lcom/mojang/serialization/Codec;fieldOf(Ljava/lang/String;)Lcom/mojang/serialization/MapCodec;"))
    private static MapCodec<ProtectedBlockProcessor> vbp$holderSet(MapCodec<ProtectedBlockProcessor> codec) {
        return NativeLootFields.wrap(codec, "value holder set", new ProtectedBlocksHolderSetDecoder());
    }

    @Inject(method = "processBlock", at = @At("HEAD"), cancellable = true)
    private void vbp$nativeSet(LevelReader level, BlockPos offset, BlockPos pos, StructureTemplate.StructureBlockInfo blockInfo,
                               StructureTemplate.StructureBlockInfo relativeBlockInfo, StructurePlaceSettings settings,
                               CallbackInfoReturnable<StructureTemplate.StructureBlockInfo> cir) {
        HolderSet<Block> set = ProtectedBlocksHolderSetDecoder.SETS.get(this);
        if (set != null) {
            cir.setReturnValue(level.getBlockState(relativeBlockInfo.pos()).is(set) ? null : relativeBlockInfo);
        }
    }
}
