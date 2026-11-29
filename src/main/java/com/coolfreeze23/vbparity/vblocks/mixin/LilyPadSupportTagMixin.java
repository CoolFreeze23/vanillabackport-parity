package com.coolfreeze23.vbparity.vblocks.mixin;

import com.coolfreeze23.vbparity.vblocks.NativeBlockTags;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** VBLK-D02: lily pads also stand on #supports_lily_pad blocks or fluids with nothing above. */
@Mixin(WaterlilyBlock.class)
public abstract class LilyPadSupportTagMixin {
    @ModifyReturnValue(method = "mayPlaceOn", at = @At("RETURN"))
    private boolean vbp$nativeTag(boolean valid, @Local(argsOnly = true) BlockState state, @Local(argsOnly = true) BlockGetter level,
                                  @Local(argsOnly = true) BlockPos pos) {
        return valid || (state.is(NativeBlockTags.SUPPORTS_LILY_PAD) || level.getFluidState(pos).is(NativeBlockTags.FLUID_SUPPORTS_LILY_PAD)) && level.getFluidState(pos.above()).isEmpty();
    }
}
