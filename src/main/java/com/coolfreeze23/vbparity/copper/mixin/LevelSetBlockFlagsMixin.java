package com.coolfreeze23.vbparity.copper.mixin;

import com.coolfreeze23.vbparity.copper.StatueSignals;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** TBLK-152: keeps the setBlock flags visible to onRemove (see StatueSignals); plus the GameTest update probe. */
@Mixin(Level.class)
public abstract class LevelSetBlockFlagsMixin {
    @WrapOperation(
        method = "setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;II)Z",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/chunk/LevelChunk;setBlockState(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Z)Lnet/minecraft/world/level/block/state/BlockState;")
    )
    private BlockState vbp$exposeFlags(
        LevelChunk chunk, BlockPos pos, BlockState state, boolean isMoving, Operation<BlockState> original, @Local(argsOnly = true, ordinal = 0) int flags
    ) {
        int previous = StatueSignals.push(flags);
        try {
            return original.call(chunk, pos, state, isMoving);
        } finally {
            StatueSignals.pop(previous);
        }
    }

    @Inject(method = "updateNeighbourForOutputSignal", at = @At("HEAD"))
    private void vbp$probe(BlockPos pos, Block block, CallbackInfo ci) {
        if (StatueSignals.probe >= 0) {
            StatueSignals.probe++;
        }
    }
}
