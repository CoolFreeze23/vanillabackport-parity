package com.coolfreeze23.vbparity.fdata.mixin;

import com.coolfreeze23.vbparity.vblocks.NativeBlockTags;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.level.block.PitcherCropBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** FIN-BLOCKS-06 (VBLK-D02 call site). Pitcher crops also stand on #supports_crops, like other crops (1.21.1: FarmBlock only). */
@Mixin(PitcherCropBlock.class)
public abstract class PitcherCropSupportTagMixin {
    @ModifyReturnValue(method = "mayPlaceOn", at = @At("RETURN"))
    private boolean vbp$nativeTag(boolean valid, @Local(argsOnly = true) BlockState state) {
        return valid || state.is(NativeBlockTags.SUPPORTS_CROPS);
    }
}
