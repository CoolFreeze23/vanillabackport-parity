package com.coolfreeze23.vbparity.systems.time.mixin.client;

import com.coolfreeze23.vbparity.systems.time.WorldBorderTicks;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.border.WorldBorder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * SYS-21 client: the client border takes its time unit from the server, and a tick-based border only steps while the
 * tick rate runs normally (native ClientLevel.tick), so it freezes with the game.
 */
@Mixin(ClientLevel.class)
public abstract class ClientLevelBorderMixin {
    @Inject(method = "<init>", at = @At("TAIL"))
    private void vbp$markClientBorder(CallbackInfo ci) {
        ((WorldBorderTicks.BorderDuck) ((ClientLevel) (Object) this).getWorldBorder()).vbp$setClientSide(true);
    }

    @WrapWithCondition(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/border/WorldBorder;tick()V"))
    private boolean vbp$tickBorderWhenRunning(WorldBorder border) {
        return !WorldBorderTicks.clientTicks() || ((ClientLevel) (Object) this).tickRateManager().runsNormally();
    }
}
