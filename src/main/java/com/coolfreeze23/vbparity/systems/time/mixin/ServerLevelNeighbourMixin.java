package com.coolfreeze23.vbparity.systems.time.mixin;

import com.coolfreeze23.vbparity.systems.time.NativeBlockPlacement;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** SYS-23: neighbour updates requested by a replaced block's onRemove during a native command placement are queued. */
@Mixin(ServerLevel.class)
public abstract class ServerLevelNeighbourMixin {
    @Inject(method = "updateNeighborsAt(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/Block;)V", at = @At("HEAD"), cancellable = true)
    private void vbp$queueUpdateNeighborsAt(BlockPos pos, Block block, CallbackInfo ci) {
        ServerLevel self = (ServerLevel) (Object) this;
        BlockPos at = pos.immutable();
        if (NativeBlockPlacement.capture(() -> self.updateNeighborsAt(at, block))) {
            ci.cancel();
        }
    }

    @Inject(method = "updateNeighborsAtExceptFromFacing", at = @At("HEAD"), cancellable = true)
    private void vbp$queueUpdateNeighborsExcept(BlockPos pos, Block block, Direction skip, CallbackInfo ci) {
        ServerLevel self = (ServerLevel) (Object) this;
        BlockPos at = pos.immutable();
        if (NativeBlockPlacement.capture(() -> self.updateNeighborsAtExceptFromFacing(at, block, skip))) {
            ci.cancel();
        }
    }

    @Inject(method = "neighborChanged(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/Block;Lnet/minecraft/core/BlockPos;)V",
            at = @At("HEAD"), cancellable = true)
    private void vbp$queueNeighborChanged(BlockPos pos, Block block, BlockPos fromPos, CallbackInfo ci) {
        ServerLevel self = (ServerLevel) (Object) this;
        BlockPos at = pos.immutable();
        BlockPos from = fromPos.immutable();
        if (NativeBlockPlacement.capture(() -> self.neighborChanged(at, block, from))) {
            ci.cancel();
        }
    }

    @Inject(method = "neighborChanged(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/Block;Lnet/minecraft/core/BlockPos;Z)V",
            at = @At("HEAD"), cancellable = true)
    private void vbp$queueNeighborChangedState(BlockState state, BlockPos pos, Block block, BlockPos fromPos, boolean moving, CallbackInfo ci) {
        ServerLevel self = (ServerLevel) (Object) this;
        BlockPos at = pos.immutable();
        BlockPos from = fromPos.immutable();
        if (NativeBlockPlacement.capture(() -> self.neighborChanged(self.getBlockState(at), at, block, from, moving))) {
            ci.cancel();
        }
    }
}
