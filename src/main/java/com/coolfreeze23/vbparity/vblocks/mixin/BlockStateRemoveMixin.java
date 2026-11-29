package com.coolfreeze23.vbparity.vblocks.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.vblocks.VBlocks;
import com.coolfreeze23.vbparity.vblocks.PistonDestroyOrder;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RedstoneTorchBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * BlockStateBase.onRemove, the entry point of every 1.21.1 removal side effect.
 * <ul>
 * <li>VBLK-R01: while a piston destroys this position, only the block entity is removed now; the rest is replayed
 * in the piston's final update pass ({@link PistonDestroyOrder}).</li>
 * <li>Trace N-NEW-9 / S-NEW-4 (native_block_update_order): native runs affectNeighborsAfterRemoval only when the
 * block changes, so a redstone torch toggling LIT sends no removal updates.</li>
 * </ul>
 */
@Mixin(BlockBehaviour.BlockStateBase.class)
public abstract class BlockStateRemoveMixin {
    @Shadow
    protected abstract BlockState asState();

    @Inject(method = "onRemove", at = @At("HEAD"), cancellable = true)
    private void vbp$nativeRemoval(Level level, BlockPos pos, BlockState newState, boolean movedByPiston, CallbackInfo ci) {
        BlockState self = this.asState();
        PistonDestroyOrder.Context context = PistonDestroyOrder.CURRENT.get();
        if (context != null && context.level == level && pos.equals(context.suppressPos)) {
            context.deferred.put(pos.immutable(), self);
            if (self.hasBlockEntity() && !self.is(newState.getBlock())) {
                level.removeBlockEntity(pos);
            }
            ci.cancel();
            return;
        }
        if (self.getBlock() instanceof RedstoneTorchBlock && self.is(newState.getBlock()) && VBlocks.on(ParityConfig.NATIVE_BLOCK_UPDATE_ORDER)) {
            ci.cancel();
        }
    }
}
