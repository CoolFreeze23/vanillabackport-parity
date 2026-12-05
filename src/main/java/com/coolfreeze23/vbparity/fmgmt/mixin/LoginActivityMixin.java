package com.coolfreeze23.vbparity.fmgmt.mixin;

import com.coolfreeze23.vbparity.fmgmt.ManagementHooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * FIN-SERVER-21: the current game reports login activity (its rate-limited {@code notification/server/activity}) when
 * the session server has verified a joining player, right after logging the player's UUID.
 */
@Mixin(targets = "net.minecraft.server.network.ServerLoginPacketListenerImpl$1")
public abstract class LoginActivityMixin {
    @Inject(
        method = "run",
        at = @At(value = "INVOKE", target = "Lorg/slf4j/Logger;info(Ljava/lang/String;Ljava/lang/Object;Ljava/lang/Object;)V", shift = At.Shift.AFTER, remap = false)
    )
    private void vbp$reportLoginActivity(CallbackInfo ci) {
        ManagementHooks.reportLoginActivity();
    }
}
