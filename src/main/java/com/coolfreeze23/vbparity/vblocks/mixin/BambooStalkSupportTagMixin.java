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

/** VBLK-D02: bamboo also stands on #supports_bamboo. */
@Mixin(BambooStalkBlock.class)
public abstract class BambooStalkSupportTagMixin {
    @WrapOperation(method = {"canSurvive", "getStateForPlacement"}, at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/block/state/BlockState;is(Lnet/minecraft/tags/TagKey;)Z"))
    private boolean vbp$nativeTag(BlockState state, TagKey<Block> tag, Operation<Boolean> original) {
        return tag == BlockTags.BAMBOO_PLANTABLE_ON ? original.call(state, tag) || state.is(NativeBlockTags.SUPPORTS_BAMBOO) : original.call(state, tag);
    }
}
