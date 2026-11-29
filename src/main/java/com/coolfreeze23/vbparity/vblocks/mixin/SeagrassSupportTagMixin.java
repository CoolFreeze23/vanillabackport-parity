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

/** VBLK-D02: seagrass also cannot stand on #cannot_support_seagrass. */
@Mixin(SeagrassBlock.class)
public abstract class SeagrassSupportTagMixin {
    @WrapOperation(method = {"mayPlaceOn"}, at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/block/state/BlockState;is(Lnet/minecraft/world/level/block/Block;)Z"))
    private boolean vbp$nativeTag(BlockState state, Block block, Operation<Boolean> original) {
        return block == Blocks.MAGMA_BLOCK ? original.call(state, block) || state.is(NativeBlockTags.CANNOT_SUPPORT_SEAGRASS) : original.call(state, block);
    }
}
