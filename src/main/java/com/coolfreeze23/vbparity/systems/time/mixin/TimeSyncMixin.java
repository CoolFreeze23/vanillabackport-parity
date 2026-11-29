package com.coolfreeze23.vbparity.systems.time.mixin;

import com.coolfreeze23.vbparity.systems.time.ServerClocks;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** SYS-22: a paused overworld clock is sent to clients as a stopped daylight cycle (native: network rate 0). */
@Mixin(MinecraftServer.class)
public abstract class TimeSyncMixin {
    @ModifyExpressionValue(method = "synchronizeTime", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/GameRules;getBoolean(Lnet/minecraft/world/level/GameRules$Key;)Z"))
    private boolean vbp$pausedClock(boolean advance) {
        return advance && !ServerClocks.overworldPaused((MinecraftServer) (Object) this);
    }
}
