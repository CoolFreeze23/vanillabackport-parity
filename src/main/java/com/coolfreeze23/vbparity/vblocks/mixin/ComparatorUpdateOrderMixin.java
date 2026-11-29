package com.coolfreeze23.vbparity.vblocks.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * VBLK-R03: native Level.updateNeighbourForOutputSignal. Only the four horizontal neighbours, in N, E, S, W order;
 * a comparator there (or behind one redstone conductor in the same direction) gets neighborChanged through the
 * normal update queue. NeoForge's version walks all six directions and updates direct comparators at once through
 * onNeighborChange. Afterwards, non-vanilla blocks still get NeoForge's onNeighborChange / getWeakChanges calls, so
 * modded comparators keep working (vanilla blocks do nothing there except the comparator, handled above).
 */
@Mixin(Level.class)
public abstract class ComparatorUpdateOrderMixin {
    @Inject(method = "updateNeighbourForOutputSignal", at = @At("HEAD"), cancellable = true)
    private void vbp$nativeOrder(BlockPos pos, Block block, CallbackInfo ci) {
        if (!ParityConfig.NATIVE_COMPARATOR_UPDATE_ORDER.get()) {
            return;
        }
        ci.cancel();
        Level self = (Level) (Object) this;
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            BlockPos relative = pos.relative(direction);
            if (self.hasChunkAt(relative)) {
                BlockState state = self.getBlockState(relative);
                if (state.is(Blocks.COMPARATOR)) {
                    self.neighborChanged(state, relative, block, pos, false);
                } else if (state.isRedstoneConductor(self, relative)) {
                    relative = relative.relative(direction);
                    state = self.getBlockState(relative);
                    if (state.is(Blocks.COMPARATOR)) {
                        self.neighborChanged(state, relative, block, pos, false);
                    }
                }
            }
        }
        for (Direction direction : Direction.values()) {
            BlockPos relative = pos.relative(direction);
            if (self.hasChunkAt(relative)) {
                BlockState state = self.getBlockState(relative);
                if (!state.is(Blocks.COMPARATOR)) {
                    state.onNeighborChange(self, relative, pos);
                }
                if (state.isRedstoneConductor(self, relative)) {
                    relative = relative.relative(direction);
                    state = self.getBlockState(relative);
                    if (!state.is(Blocks.COMPARATOR) && state.getWeakChanges(self, relative)) {
                        self.neighborChanged(state, relative, block, pos, false);
                    }
                }
            }
        }
    }
}
