package com.coolfreeze23.vbparity.systems.time.mixin;

import com.coolfreeze23.vbparity.systems.time.ServerClocks;
import com.coolfreeze23.vbparity.systems.time.TimeRegistries;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.GameRules;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * SYS-22: the overworld clock (1.21.1 day time) does not advance while paused, and sleeping moves the level's default
 * clock to the {@code minecraft:wake_up_from_sleep} time marker (native ServerLevel.tick), so a datapack timeline can
 * move that marker. With the default data the marker is tick 0 of each 24000-tick day, the same as 1.21.1.
 */
@Mixin(ServerLevel.class)
public abstract class ServerLevelTimeMixin {
    @ModifyExpressionValue(method = "tickTime", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/GameRules;getBoolean(Lnet/minecraft/world/level/GameRules$Key;)Z"))
    private boolean vbp$pausedClock(boolean advance) {
        ServerLevel self = (ServerLevel) (Object) this;
        return advance && !ServerClocks.overworldPaused(self.getServer());
    }

    @ModifyArg(method = "tick", at = @At(value = "INVOKE",
            target = "Lnet/neoforged/neoforge/event/EventHooks;onSleepFinished(Lnet/minecraft/server/level/ServerLevel;JJ)J"), index = 1)
    private long vbp$wakeUpMarker(long newTime) {
        ServerLevel self = (ServerLevel) (Object) this;
        if (!ServerClocks.enabled()) {
            return newTime;
        }
        var clock = ServerClocks.defaultClock(self);
        if (clock.isEmpty()) {
            return self.getDayTime();
        }
        if (!clock.get().equals(TimeRegistries.OVERWORLD)) {
            ServerClocks.moveToTimeMarker(self.getServer(), clock.get(), TimeRegistries.WAKE_UP_FROM_SLEEP);
            return self.getDayTime();
        }
        return ServerClocks.timeAtNextMarker(self.getServer(), clock.get(), TimeRegistries.WAKE_UP_FROM_SLEEP).orElse(self.getDayTime());
    }
}
