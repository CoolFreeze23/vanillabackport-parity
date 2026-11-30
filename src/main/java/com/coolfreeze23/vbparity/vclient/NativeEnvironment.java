package com.coolfreeze23.vbparity.vclient;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.dimension.BuiltinDimensionTypes;

/**
 * The few native environment attributes the client ports need, evaluated the way 26.2 evaluates them for the vanilla
 * overworld and Nether: dimension value, then the {@code minecraft:day} timeline track (period 24000, linear segments,
 * wrap-around between the last and first keyframe, sampled at the day time), then the rain and thunder layers of
 * {@code WeatherAttributes} (alpha-blend modifiers, state-change lerp by rain level minus thunder and by thunder level),
 * then the lightning layer ({@code ClientLevel}: sky light factor 1 while the sky flashes). Colours are ints in ARGB
 * like native and use native {@code ARGB.srgbLerp}/{@code alphaBlend} integer maths.
 */
public final class NativeEnvironment {
    private NativeEnvironment() {
    }

    public enum Kind { OVERWORLD, NETHER, OTHER }

    /** {@code Timelines.NIGHT_SKY_LIGHT_COLOR} = colorFromFloat(1, 0.48, 0.48, 1). */
    public static final int NIGHT_SKY_LIGHT_COLOR = 0xFF7A7AFF;
    /** {@code DimensionDefaults.BLOCK_LIGHT_TINT}. */
    public static final int BLOCK_LIGHT_TINT = 0xFFFFD88C;
    /** {@code DimensionDefaults.NIGHT_VISION_COLOR}. */
    public static final int NIGHT_VISION_COLOR = 0xFF999999;

    public static Kind kind(ClientLevel level) {
        var effects = level.dimensionType().effectsLocation();
        if (BuiltinDimensionTypes.OVERWORLD_EFFECTS.equals(effects)) {
            return Kind.OVERWORLD;
        }
        if (BuiltinDimensionTypes.NETHER_EFFECTS.equals(effects)) {
            return Kind.NETHER;
        }
        return Kind.OTHER;
    }

    private static final int[] DAY_TICKS = {730, 11270, 13140, 22860};
    private static final float[] SKY_FACTOR_KEYS = {1.0F, 1.0F, 0.24F, 0.24F};
    private static final int[] SKY_COLOR_KEYS = {0xFFFFFFFF, 0xFFFFFFFF, NIGHT_SKY_LIGHT_COLOR, NIGHT_SKY_LIGHT_COLOR};

    /** Index of the segment and the alpha within it, for a 4-keyframe track with period 24000 (KeyframeTrackSampler). */
    private static float segment(long dayTime, int[] out) {
        long t = Math.floorMod(dayTime, 24000L);
        int n = DAY_TICKS.length;
        int fromT;
        int toT;
        int from;
        int to;
        if (t < DAY_TICKS[0]) {
            from = n - 1; to = 0; fromT = DAY_TICKS[n - 1] - 24000; toT = DAY_TICKS[0];
        } else if (t >= DAY_TICKS[n - 1]) {
            from = n - 1; to = 0; fromT = DAY_TICKS[n - 1]; toT = DAY_TICKS[0] + 24000;
        } else {
            int i = 0;
            while (t >= DAY_TICKS[i + 1]) {
                i++;
            }
            from = i; to = i + 1; fromT = DAY_TICKS[i]; toT = DAY_TICKS[i + 1];
        }
        out[0] = from;
        out[1] = to;
        if (t <= fromT) {
            return 0.0F;
        }
        if (t >= toT) {
            return 1.0F;
        }
        return (float) (t - fromT) / (toT - fromT);
    }

    /** The camera probe's minecraft:visual attribute (environment-attribute system), else the built-in native default. */
    public static float skyLightFactor(ClientLevel level, float partialTicks) {
        Float attribute = com.coolfreeze23.vbparity.sweep.env.client.EnvClient.probe(level, com.coolfreeze23.vbparity.sweep.env.EnvAttributes.SKY_LIGHT_FACTOR, partialTicks);
        return attribute != null ? attribute : skyLightFactor(level);
    }

    public static float skyLightFactor(ClientLevel level) {
        Kind kind = kind(level);
        if (kind == Kind.NETHER) {
            return 0.0F;
        }
        int[] seg = new int[2];
        float a = segment(level.getDayTime(), seg);
        // Timeline modifier "multiply" on the dimension default 1.0.
        float value = 1.0F * Mth.lerp(a, SKY_FACTOR_KEYS[seg[0]], SKY_FACTOR_KEYS[seg[1]]);
        float thunder = level.getThunderLevel(1.0F);
        float rain = level.getRainLevel(1.0F) - thunder;
        if (rain > 0.0F) {
            value = Mth.lerp(rain, value, Mth.lerp(0.3125F, value, 0.24F));
        }
        if (thunder > 0.0F) {
            value = Mth.lerp(thunder, value, Mth.lerp(0.52734375F, value, 0.24F));
        }
        if (level.getSkyFlashTime() > 0) {
            value = 1.0F;
        }
        return value;
    }

    /** The camera probe's minecraft:visual attribute (environment-attribute system), else the built-in native default. */
    public static int skyLightColor(ClientLevel level, float partialTicks) {
        Integer attribute = com.coolfreeze23.vbparity.sweep.env.client.EnvClient.probe(level, com.coolfreeze23.vbparity.sweep.env.EnvAttributes.SKY_LIGHT_COLOR, partialTicks);
        return attribute != null ? attribute : skyLightColor(level);
    }

    public static int skyLightColor(ClientLevel level) {
        if (kind(level) == Kind.NETHER) {
            return NIGHT_SKY_LIGHT_COLOR;
        }
        int[] seg = new int[2];
        float a = segment(level.getDayTime(), seg);
        int value = multiply(0xFFFFFFFF, srgbLerp(a, SKY_COLOR_KEYS[seg[0]], SKY_COLOR_KEYS[seg[1]]));
        float thunder = level.getThunderLevel(1.0F);
        float rain = level.getRainLevel(1.0F) - thunder;
        if (rain > 0.0F) {
            value = srgbLerp(rain, value, alphaBlend(value, withAlpha(0.3125F, NIGHT_SKY_LIGHT_COLOR)));
        }
        if (thunder > 0.0F) {
            value = srgbLerp(thunder, value, alphaBlend(value, withAlpha(0.52734375F, NIGHT_SKY_LIGHT_COLOR)));
        }
        return value;
    }

    /** The camera probe's minecraft:visual attribute (environment-attribute system), else the built-in native default. */
    public static int ambientLightColor(ClientLevel level, float partialTicks) {
        Integer attribute = com.coolfreeze23.vbparity.sweep.env.client.EnvClient.probe(level, com.coolfreeze23.vbparity.sweep.env.EnvAttributes.AMBIENT_LIGHT_COLOR, partialTicks);
        return attribute != null ? attribute : ambientLightColor(level);
    }

    public static int ambientLightColor(ClientLevel level) {
        return kind(level) == Kind.NETHER ? 0xFF302821 : 0xFF0A0A0A;
    }

    // --- native ARGB integer maths ---

    static int withAlpha(float alpha, int rgb) {
        return Mth.floor(alpha * 255.0F) << 24 | rgb & 0xFFFFFF;
    }

    static int lerpInt(float alpha, int p0, int p1) {
        return p0 + Mth.floor(alpha * (p1 - p0));
    }

    public static int srgbLerp(float alpha, int p0, int p1) {
        return lerpInt(alpha, p0 >>> 24, p1 >>> 24) << 24
            | lerpInt(alpha, p0 >> 16 & 255, p1 >> 16 & 255) << 16
            | lerpInt(alpha, p0 >> 8 & 255, p1 >> 8 & 255) << 8
            | lerpInt(alpha, p0 & 255, p1 & 255);
    }

    static int multiply(int lhs, int rhs) {
        return ((lhs >>> 24) * (rhs >>> 24) / 255) << 24
            | ((lhs >> 16 & 255) * (rhs >> 16 & 255) / 255) << 16
            | ((lhs >> 8 & 255) * (rhs >> 8 & 255) / 255) << 8
            | (lhs & 255) * (rhs & 255) / 255;
    }

    static int alphaBlend(int destination, int source) {
        int da = destination >>> 24;
        int sa = source >>> 24;
        if (sa == 255) {
            return source;
        } else if (sa == 0) {
            return destination;
        }
        int a = sa + da * (255 - sa) / 255;
        return a << 24
            | blendChannel(a, sa, destination >> 16 & 255, source >> 16 & 255) << 16
            | blendChannel(a, sa, destination >> 8 & 255, source >> 8 & 255) << 8
            | blendChannel(a, sa, destination & 255, source & 255);
    }

    private static int blendChannel(int resultAlpha, int sourceAlpha, int destination, int source) {
        return (source * sourceAlpha + destination * (resultAlpha - sourceAlpha)) / resultAlpha;
    }

    public static float red(int c) {
        return (c >> 16 & 255) / 255.0F;
    }

    public static float green(int c) {
        return (c >> 8 & 255) / 255.0F;
    }

    public static float blue(int c) {
        return (c & 255) / 255.0F;
    }

    public static int blockLightTint(ClientLevel level, float partialTicks) {
        Integer attribute = com.coolfreeze23.vbparity.sweep.env.client.EnvClient.probe(level, com.coolfreeze23.vbparity.sweep.env.EnvAttributes.BLOCK_LIGHT_TINT, partialTicks);
        return attribute != null ? attribute : BLOCK_LIGHT_TINT;
    }

    public static int nightVisionColor(ClientLevel level, float partialTicks) {
        Integer attribute = com.coolfreeze23.vbparity.sweep.env.client.EnvClient.probe(level, com.coolfreeze23.vbparity.sweep.env.EnvAttributes.NIGHT_VISION_COLOR, partialTicks);
        return attribute != null ? attribute : NIGHT_VISION_COLOR;
    }
}
