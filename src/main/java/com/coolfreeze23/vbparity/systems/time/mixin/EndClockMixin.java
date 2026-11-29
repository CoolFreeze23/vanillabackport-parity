package com.coolfreeze23.vbparity.systems.time.mixin;

import com.coolfreeze23.vbparity.misc.EndClock;
import com.coolfreeze23.vbparity.systems.time.ServerClocks;
import net.minecraft.server.MinecraftServer;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** SYS-22: the End clock advances with its native rate and pause (ClockInstance.tick) instead of one tick per tick. */
@Mixin(value = EndClock.class, remap = false)
public abstract class EndClockMixin {
    @Inject(method = "advance", at = @At("HEAD"), cancellable = true)
    private static void vbp$nativeClockTick(EndClock.Data data, boolean advanceTime, boolean runsNormally, CallbackInfo ci) {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null || !ServerClocks.enabled()) {
            return;
        }
        if (runsNormally && advanceTime) {
            ServerClocks.tickEndClock(server, data);
        }
        ci.cancel();
    }
}
