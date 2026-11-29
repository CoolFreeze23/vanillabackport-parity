package com.coolfreeze23.vbparity.systems.time.mixin;

import com.coolfreeze23.vbparity.systems.time.NativeBlockPlacement;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * SYS-23: under a native command placement, the replaced block's onRemove neighbour updates are queued
 * (NativeBlockPlacement) and a strict placement skips the new block's onPlace (native UPDATE_SKIP_ON_PLACE).
 * Outside a command placement both calls run unchanged.
 */
@Mixin(LevelChunk.class)
public abstract class LevelChunkPlacementMixin {
    @WrapOperation(method = "setBlockState", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/state/BlockState;onRemove(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Z)V"))
    private void vbp$queueRemovalEffects(BlockState oldState, Level level, BlockPos pos, BlockState newState, boolean moving, Operation<Void> original) {
        NativeBlockPlacement.wrapRemoval(oldState, level, pos, newState, () -> original.call(oldState, level, pos, newState, moving));
    }

    @WrapWithCondition(method = "setBlockState", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/state/BlockState;onPlace(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Z)V"))
    private boolean vbp$skipOnPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean moving) {
        return !NativeBlockPlacement.skipOnPlace();
    }
}
