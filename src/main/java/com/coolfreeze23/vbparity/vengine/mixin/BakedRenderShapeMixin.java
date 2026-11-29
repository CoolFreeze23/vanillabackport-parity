package com.coolfreeze23.vbparity.vengine.mixin;

import com.coolfreeze23.vbparity.vengine.BakedBedsSigns;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** CL-18: native render shape MODEL for the baked beds and signs (1.21.1: bed ENTITYBLOCK_ANIMATED, signs INVISIBLE). */
@Mixin({BedBlock.class, BaseEntityBlock.class})
public abstract class BakedRenderShapeMixin {
    @Inject(method = "getRenderShape", at = @At("HEAD"), cancellable = true)
    private void vbp$bakedModel(BlockState state, CallbackInfoReturnable<RenderShape> cir) {
        if (BakedBedsSigns.baked((Block) (Object) this)) {
            cir.setReturnValue(RenderShape.MODEL);
        }
    }
}
