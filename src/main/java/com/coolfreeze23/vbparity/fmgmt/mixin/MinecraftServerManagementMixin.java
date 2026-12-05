package com.coolfreeze23.vbparity.fmgmt.mixin;

import com.coolfreeze23.vbparity.fmgmt.ManagementHooks;
import java.util.function.BooleanSupplier;
import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * FIN-SERVER-21: save started/completed notifications around a full save, the management connections' tick after each
 * server tick, and the login-activity monitor at the end of each tick's children (all inactive without a management
 * server for this server).
 */
@Mixin(MinecraftServer.class)
public abstract class MinecraftServerManagementMixin {
    @Inject(method = "saveAllChunks", at = @At("HEAD"))
    private void vbp$saveStarted(boolean suppressLog, boolean flush, boolean forced, CallbackInfoReturnable<Boolean> cir) {
        ManagementHooks.saveStarted((MinecraftServer) (Object) this);
    }

    @Inject(method = "saveAllChunks", at = @At("RETURN"))
    private void vbp$saveCompleted(boolean suppressLog, boolean flush, boolean forced, CallbackInfoReturnable<Boolean> cir) {
        ManagementHooks.saveCompleted((MinecraftServer) (Object) this);
    }

    @Inject(method = "tickServer", at = @At("TAIL"))
    private void vbp$tickManagement(BooleanSupplier haveTime, CallbackInfo ci) {
        ManagementHooks.tickServer((MinecraftServer) (Object) this);
    }

    @Inject(method = "tickChildren", at = @At("TAIL"))
    private void vbp$tickActivityMonitor(BooleanSupplier haveTime, CallbackInfo ci) {
        ManagementHooks.tickChildren((MinecraftServer) (Object) this);
    }
}
