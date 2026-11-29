package com.coolfreeze23.vbparity.vblocks.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.TripWireHookBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Native TripWireHookBlock.calculateState (trace finding S-NEW-5). After the receiving hook has been set and
 * notified, native stops when the source hook is no longer there (it was removed by that update, or the call comes
 * from the hook's own removal) and runs onRemoved(newState) instead: no detach sounds or game events, no string
 * reset, and no re-placing of a hook that already dropped (the 1.21.1 duplication). The final string loop only
 * re-sets tripwire or hooks, not any non-air block.
 */
@Mixin(TripWireHookBlock.class)
public abstract class TripWireHookMixin {
    @Inject(method = "calculateState", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/block/TripWireHookBlock;notifyNeighbors(Lnet/minecraft/world/level/block/Block;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;)V",
        ordinal = 0, shift = At.Shift.AFTER), cancellable = true)
    private static void vbp$stopWhenSourceGone(Level level, BlockPos pos, BlockState hookState, boolean attaching, boolean shouldNotifyNeighbours,
                                                int searchRange, BlockState state, CallbackInfo ci, @Local(ordinal = 2) BlockState newState) {
        if (!ParityConfig.NATIVE_TRIPWIRE_HOOK.get() || level.getBlockState(pos).is(Blocks.TRIPWIRE_HOOK)) {
            return;
        }
        ci.cancel();
        // native onRemoved(newState, level, pos)
        boolean attached = newState.getValue(TripWireHookBlock.ATTACHED);
        boolean powered = newState.getValue(TripWireHookBlock.POWERED);
        if (attached || powered) {
            TripWireHookBlock.calculateState(level, pos, newState, true, false, -1, null);
        }
        if (powered) {
            level.updateNeighborsAt(pos, newState.getBlock());
            level.updateNeighborsAt(pos.relative(newState.getValue(TripWireHookBlock.FACING).getOpposite()), newState.getBlock());
        }
    }

    @WrapOperation(method = "calculateState", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;isAir()Z"))
    private static boolean vbp$onlyWireOrHook(BlockState state, Operation<Boolean> original) {
        if (ParityConfig.NATIVE_TRIPWIRE_HOOK.get()) {
            return !(state.is(Blocks.TRIPWIRE) || state.is(Blocks.TRIPWIRE_HOOK));
        }
        return original.call(state);
    }
}
