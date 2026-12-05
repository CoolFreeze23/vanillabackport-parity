package com.coolfreeze23.vbparity.fmgmt.mixin;

import com.coolfreeze23.vbparity.fmgmt.ManagementHooks;
import net.minecraft.server.dedicated.DedicatedServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * FIN-SERVER-21: the dedicated server starts the management server (when server.properties enables it), announces
 * {@code server/started} when it is up and {@code server/stopping} when it stops, and closes the management server on exit.
 */
@Mixin(DedicatedServer.class)
public abstract class DedicatedServerManagementMixin {
    @Inject(method = "initServer", at = @At("HEAD"))
    private void vbp$startManagementServer(CallbackInfoReturnable<Boolean> cir) {
        ManagementHooks.startDedicated((DedicatedServer) (Object) this);
    }

    @Inject(method = "initServer", at = @At("RETURN"))
    private void vbp$announceStarted(CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ()) {
            ManagementHooks.serverStarted();
        }
    }

    @Inject(method = "stopServer", at = @At("HEAD"))
    private void vbp$announceStopping(CallbackInfo ci) {
        ManagementHooks.serverShuttingDown();
    }

    @Inject(method = "onServerExit", at = @At("TAIL"))
    private void vbp$stopManagementServer(CallbackInfo ci) {
        ManagementHooks.stop();
    }
}
