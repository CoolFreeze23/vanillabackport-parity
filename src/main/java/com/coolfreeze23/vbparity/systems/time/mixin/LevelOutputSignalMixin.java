package com.coolfreeze23.vbparity.systems.time.mixin;

import com.coolfreeze23.vbparity.systems.time.NativeBlockPlacement;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** SYS-23: comparator updates requested by a replaced block's onRemove during a native command placement are queued. */
@Mixin(Level.class)
public abstract class LevelOutputSignalMixin {
    @Inject(method = "updateNeighbourForOutputSignal", at = @At("HEAD"), cancellable = true)
    private void vbp$queueOutputSignal(BlockPos pos, Block block, CallbackInfo ci) {
        if ((Object) this instanceof ServerLevel self) {
            BlockPos at = pos.immutable();
            if (NativeBlockPlacement.capture(() -> self.updateNeighbourForOutputSignal(at, block))) {
                ci.cancel();
            }
        }
    }
}
