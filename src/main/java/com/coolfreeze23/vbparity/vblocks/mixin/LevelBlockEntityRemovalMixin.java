package com.coolfreeze23.vbparity.vblocks.mixin;

import com.coolfreeze23.vbparity.vblocks.PistonDestroyOrder;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** VBLK-R01: a replayed piston removal must not remove the block entity that now sits at the position. */
@Mixin(Level.class)
public abstract class LevelBlockEntityRemovalMixin {
    @Inject(method = "removeBlockEntity", at = @At("HEAD"), cancellable = true)
    private void vbp$keepDuringReplay(BlockPos pos, CallbackInfo ci) {
        PistonDestroyOrder.Context context = PistonDestroyOrder.CURRENT.get();
        if (context != null && context.level == (Object) this && pos.equals(context.replayPos)) {
            ci.cancel();
        }
    }
}
