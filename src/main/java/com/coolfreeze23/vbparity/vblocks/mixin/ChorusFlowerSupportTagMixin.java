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

/** VBLK-D02: chorus flowers also stand on #supports_chorus_flower. */
@Mixin(ChorusFlowerBlock.class)
public abstract class ChorusFlowerSupportTagMixin {
    @WrapOperation(method = {"canSurvive"}, at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/block/state/BlockState;is(Lnet/minecraft/world/level/block/Block;)Z"))
    private boolean vbp$nativeTag(BlockState state, Block block, Operation<Boolean> original) {
        return block == Blocks.END_STONE ? original.call(state, block) || state.is(NativeBlockTags.SUPPORTS_CHORUS_FLOWER) : original.call(state, block);
    }
}
