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

/** VBLK-D02: snow layers also refuse #cannot_support_snow_layer and always stand on #support_override_snow_layer. */
@Mixin(SnowLayerBlock.class)
public abstract class SnowLayerCannotTagMixin {
    @WrapOperation(method = {"canSurvive"}, at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/block/state/BlockState;is(Lnet/minecraft/tags/TagKey;)Z"))
    private boolean vbp$nativeTag(BlockState state, TagKey<Block> tag, Operation<Boolean> original) {
        if (tag == BlockTags.SNOW_LAYER_CANNOT_SURVIVE_ON) {
            return original.call(state, tag) || state.is(NativeBlockTags.CANNOT_SUPPORT_SNOW_LAYER);
        }
        if (tag == BlockTags.SNOW_LAYER_CAN_SURVIVE_ON) {
            return original.call(state, tag) || state.is(NativeBlockTags.SUPPORT_OVERRIDE_SNOW_LAYER);
        }
        return original.call(state, tag);
    }
}
