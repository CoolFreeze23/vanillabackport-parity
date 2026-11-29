package com.coolfreeze23.vbparity.vworld;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;

/** WORLD-06 and WORLD-21: native weather gating and the native day-timeline sky darkening. */
public final class NativeWeather {
    private NativeWeather() {
    }

    /** Native {@code Level.canHaveWeather()}: sky light, no ceiling, not the End. */
    public static boolean canHaveWeather(Level level) {
        return level.dimensionType().hasSkyLight() && !level.dimensionType().hasCeiling() && level.dimension() != Level.END;
    }

    public static boolean endWeatherOn() {
        return WorldSwitches.on(ParityConfig.NATIVE_END_WEATHER);
    }

    // The 26.2 "day" timeline, gameplay/sky_light_level track (multiply, linear, period 24000).
    private static final int[] TICKS = {133, 11867, 13670, 22330};
    private static final float[] VALUES = {1.0F, 1.0F, 0.26666668F, 0.26666668F};
    private static final int PERIOD = 24000;

    /** Native KeyframeTrackSampler.sample for the sky_light_level track, segments baked with the period. */
    public static float dayMultiplier(long dayTime) {
        long t = Math.floorMod(dayTime, PERIOD);
        int last = TICKS.length - 1;
        // segment list: [last - period -> first], [k -> k+1]..., [last -> first + period]
        int[] from = new int[TICKS.length + 1];
        int[] to = new int[TICKS.length + 1];
        float[] fromV = new float[TICKS.length + 1];
        float[] toV = new float[TICKS.length + 1];
        from[0] = TICKS[last] - PERIOD;
        to[0] = TICKS[0];
        fromV[0] = VALUES[last];
        toV[0] = VALUES[0];
        for (int i = 0; i < last; i++) {
            from[i + 1] = TICKS[i];
            to[i + 1] = TICKS[i + 1];
            fromV[i + 1] = VALUES[i];
            toV[i + 1] = VALUES[i + 1];
        }
        from[TICKS.length] = TICKS[last];
        to[TICKS.length] = TICKS[0] + PERIOD;
        fromV[TICKS.length] = VALUES[last];
        toV[TICKS.length] = VALUES[0];
        int s = TICKS.length;
        for (int i = 0; i < from.length; i++) {
            if (t < to[i]) {
                s = i;
                break;
            }
        }
        if (t <= from[s]) {
            return fromV[s];
        } else if (t >= to[s]) {
            return toV[s];
        }
        float alpha = (float) (t - from[s]) / (to[s] - from[s]);
        return Mth.lerp(alpha, fromV[s], toV[s]);
    }

    /** Native sky light level: 15 x day multiplier, then the rain and thunder layers (WeatherAttributes). */
    public static float skyLightLevel(long dayTime, float rain, float thunder, boolean weather) {
        float value = 15.0F * dayMultiplier(dayTime);
        if (weather) {
            float rainOnly = rain - thunder;
            if (rainOnly > 0.0F) {
                float rainValue = Mth.lerp(0.3125F, value, 4.0F);
                value = Mth.lerp(rainOnly, value, rainValue);
            }
            if (thunder > 0.0F) {
                float thunderValue = Mth.lerp(0.52734375F, value, 4.0F);
                value = Mth.lerp(thunder, value, thunderValue);
            }
        }
        return Mth.clamp(value, 0.0F, 15.0F);
    }

    /** Native {@code (int)(15 - sky_light_level)}. */
    public static int skyDarken(long dayTime, float rain, float thunder, boolean weather) {
        return (int) (15.0F - skyLightLevel(dayTime, rain, thunder, weather));
    }
}
