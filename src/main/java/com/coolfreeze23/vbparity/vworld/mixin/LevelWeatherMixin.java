package com.coolfreeze23.vbparity.vworld.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.vworld.NativeWeather;
import com.coolfreeze23.vbparity.vworld.WorldSwitches;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * WORLD-06: native prepareWeather only runs where the level can have weather (not the End, which VB gives sky light).
 * WORLD-21: native sky darkening is {@code (int)(15 - sky_light_level)} from the day timeline plus the weather layers,
 * for dimensions without fixed time; fixed-time dimensions keep 1.21.1 (it gives the same values there).
 */
@Mixin(Level.class)
public abstract class LevelWeatherMixin {
    @Shadow
    private int skyDarken;

    @Shadow
    public abstract float getRainLevel(float delta);

    @Shadow
    public abstract float getThunderLevel(float delta);

    @Shadow
    public abstract long getDayTime();

    @Inject(method = "prepareWeather", at = @At("HEAD"), cancellable = true)
    private void vbp$noWeatherHere(CallbackInfo ci) {
        if (NativeWeather.endWeatherOn() && !NativeWeather.canHaveWeather((Level) (Object) this)) {
            ci.cancel();
        }
    }

    @Inject(method = "updateSkyBrightness", at = @At("HEAD"), cancellable = true)
    private void vbp$nativeSkyDarken(CallbackInfo ci) {
        Level self = (Level) (Object) this;
        com.coolfreeze23.vbparity.sweep.env.EnvSystem env = WorldSwitches.on(ParityConfig.NATIVE_SKY_DARKEN)
                ? com.coolfreeze23.vbparity.sweep.env.EnvRuntime.system(self) : null;
        if (env != null) {
            // Native Level.updateSkyBrightness: (int)(15 - sky_light_level), the dimension value of the attribute system.
            this.skyDarken = (int) (15.0F - env.getDimensionValue(com.coolfreeze23.vbparity.sweep.env.EnvAttributes.SKY_LIGHT_LEVEL));
            ci.cancel();
            return;
        }
        if (!self.dimensionType().hasFixedTime() && WorldSwitches.on(ParityConfig.NATIVE_SKY_DARKEN)) {
            boolean weather = !NativeWeather.endWeatherOn() || NativeWeather.canHaveWeather(self);
            this.skyDarken = NativeWeather.skyDarken(this.getDayTime(), this.getRainLevel(1.0F), this.getThunderLevel(1.0F), weather);
            ci.cancel();
        }
    }
}
