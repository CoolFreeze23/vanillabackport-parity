package com.coolfreeze23.vbparity.vblocks.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.PitcherCropBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Trace N-NEW-4: native PitcherCropBlock.canGrow needs the space above the lower half inside the build height. */
@Mixin(PitcherCropBlock.class)
public abstract class PitcherCropGrowMixin {
    @Inject(method = "canGrow", at = @At("HEAD"), cancellable = true)
    private void vbp$insideBuildHeight(LevelReader level, BlockPos pos, BlockState state, int age, CallbackInfoReturnable<Boolean> cir) {
        if (ParityConfig.NATIVE_BONEMEAL_TARGETS.get() && level.isOutsideBuildHeight(pos.above())) {
            cir.setReturnValue(false);
        }
    }
}
