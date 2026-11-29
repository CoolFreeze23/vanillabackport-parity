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

/** VBLK-D02: attached stems also stand on #supports_pumpkin_stem / #supports_melon_stem. */
@Mixin(AttachedStemBlock.class)
public abstract class AttachedStemSupportTagMixin {
    @ModifyReturnValue(method = "mayPlaceOn", at = @At("RETURN"))
    private boolean vbp$nativeTag(boolean valid, @Local(argsOnly = true) BlockState state, @Local(argsOnly = true) BlockGetter level,
                                  @Local(argsOnly = true) BlockPos pos) {
        return valid || state.is((Object) this == Blocks.ATTACHED_PUMPKIN_STEM ? NativeBlockTags.SUPPORTS_PUMPKIN_STEM : NativeBlockTags.SUPPORTS_MELON_STEM);
    }
}
