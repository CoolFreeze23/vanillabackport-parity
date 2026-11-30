package com.coolfreeze23.vbparity.engine.mixin;

import com.coolfreeze23.vbparity.engine.EngineClock;
import java.util.function.BooleanSupplier;
import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** ENG-A01: the clocks advance after the tick functions and before the first level ticks (native tickChildren). */
@Mixin(MinecraftServer.class)
public abstract class MinecraftServerClockMixin {
    @Inject(method = "tickChildren", at = @At(value = "INVOKE_STRING",
            target = "Lnet/minecraft/util/profiling/ProfilerFiller;popPush(Ljava/lang/String;)V", args = "ldc=levels"))
    private void vbp$clocksBeforeLevels(BooleanSupplier hasTimeLeft, CallbackInfo ci) {
        if (EngineClock.on()) {
            EngineClock.tickClocks((MinecraftServer) (Object) this);
        }
    }
}
