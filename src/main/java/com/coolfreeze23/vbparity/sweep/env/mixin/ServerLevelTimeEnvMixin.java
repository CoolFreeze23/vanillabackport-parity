package com.coolfreeze23.vbparity.sweep.env.mixin;

import com.coolfreeze23.vbparity.sweep.env.EnvRuntime;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Native ServerClockManager: changing a clock invalidates the attribute caches at once (here: setting the day time). */
@Mixin(ServerLevel.class)
public abstract class ServerLevelTimeEnvMixin {
    @Inject(method = "setDayTime", at = @At("TAIL"))
    private void vbparity$invalidate(long time, CallbackInfo ci) {
        EnvRuntime.invalidateAllTicks(((ServerLevel) (Object) this).getServer());
    }
}
