package com.coolfreeze23.vbparity.fnet.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.server.level.ChunkTrackingView;
import net.minecraft.world.level.ChunkPos;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * FIN-SERVER-19: native {@code ChunkTrackingView.isWithinDistance} with neighbours keeps a buffer of 2 chunks on both
 * axes, so the diagonal chunks next to the view circle are sent too (1.21.1 widens only the longer axis).
 */
@Mixin(ChunkTrackingView.Positioned.class)
public abstract class ChunkTrackingViewPositionedMixin {
    @Shadow
    @Final
    private ChunkPos center;
    @Shadow
    @Final
    private int viewDistance;

    @Inject(method = "contains(IIZ)Z", at = @At("HEAD"), cancellable = true)
    private void vbp$nativeNeighbours(int x, int z, boolean includeOuter, CallbackInfoReturnable<Boolean> cir) {
        if (includeOuter && ParityConfig.on(ParityConfig.NATIVE_CHUNK_TRACKING_SHAPE)) {
            long dx = Math.max(0, Math.abs(x - this.center.x) - 2);
            long dz = Math.max(0, Math.abs(z - this.center.z) - 2);
            cir.setReturnValue(dx * dx + dz * dz < (long) this.viewDistance * this.viewDistance);
        }
    }
}
