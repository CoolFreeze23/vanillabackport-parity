package com.coolfreeze23.vbparity.fblocks.mixin;

import com.coolfreeze23.vbparity.fblocks.FBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.HoneyBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * FIN-BLOCKS-01: with native_inside_block_path on, entityInside runs after travel (gravity and drag already applied),
 * as natively. The native slide tests and stores the motion converted to and from the pre-gravity value; the 1.21.1
 * bodies were written for the in-move call and slow sliding to -0.05 instead of native -0.1274 per tick.
 */
@Mixin(HoneyBlock.class)
public abstract class HoneyBlockSlideMixin {
    @Inject(method = "isSlidingDown", at = @At("HEAD"), cancellable = true)
    private void vbp$nativeIsSlidingDown(BlockPos pos, Entity entity, CallbackInfoReturnable<Boolean> cir) {
        if (FBlocks.insidePath()) {
            cir.setReturnValue(FBlocks.honeyIsSlidingDown(pos, entity));
        }
    }

    @Inject(method = "doSlideMovement", at = @At("HEAD"), cancellable = true)
    private void vbp$nativeDoSlideMovement(Entity entity, CallbackInfo ci) {
        if (FBlocks.insidePath()) {
            FBlocks.honeyDoSlideMovement(entity);
            ci.cancel();
        }
    }
}
