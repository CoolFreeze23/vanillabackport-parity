package com.coolfreeze23.vbparity.vui.mixin.client;

import com.coolfreeze23.vbparity.vui.LeavesCutout;
import com.coolfreeze23.vbparity.vui.NativeOptions;
import com.coolfreeze23.vbparity.vui.NativeWeather;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The Fancy/Fast call sites of LevelRenderer, split like native: rain and snow are drawn to the "Weather Radius"
 * (native WeatherEffectRenderer radius = options.weatherRadius), weather particles and rain sounds use native
 * ClientLevel.tickWeatherEffects, and leaves follow the "Cutout Leaves" option.
 */
@Mixin(LevelRenderer.class)
public abstract class LevelRendererGraphicsOptionsMixin {
    @Redirect(method = "renderSnowAndRain", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;useFancyGraphics()Z"))
    private boolean vbp$noFancyBranch() {
        return !NativeOptions.on() && Minecraft.useFancyGraphics();
    }

    @ModifyConstant(method = "renderSnowAndRain", constant = @Constant(intValue = 5, ordinal = 0))
    private int vbp$weatherRadius(int radius) {
        return NativeOptions.on() ? NativeOptions.WEATHER_RADIUS.get() : radius;
    }

    @Inject(method = "tickRain", at = @At("HEAD"), cancellable = true)
    private void vbp$nativeWeatherTick(Camera camera, CallbackInfo ci) {
        if (NativeOptions.on()) {
            NativeWeather.tick((LevelRenderer) (Object) this, camera);
            ci.cancel();
        }
    }

    @Redirect(method = "allChanged", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;useFancyGraphics()Z"))
    private boolean vbp$cutoutLeaves() {
        boolean cutout = NativeOptions.cutoutLeaves();
        LeavesCutout.cutout = !NativeOptions.on() || cutout;
        return cutout;
    }
}
