package com.coolfreeze23.vbparity.vblocks;

import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;

/**
 * Trace D-NEW-7: native overworld SUN_ANGLE (timeline day: keyframes 0 deg and 360 deg at tick 6000, period 24000,
 * easing EasingType.symmetricCubicBezier(0.362, 0.241)), ported from EasingType.CubicBezier (4 Newton-Raphson steps,
 * then bisection), in float as native.
 */
public final class NativeSunAngle {
    private static final float X1 = 0.362F;
    private static final float Y1 = 0.241F;
    private static final float X2 = 1.0F - X1;
    private static final float Y2 = 1.0F - Y1;
    private static final float XA = 3.0F * X1 - 3.0F * X2 + 1.0F;
    private static final float XB = -6.0F * X1 + 3.0F * X2;
    private static final float XC = 3.0F * X1;
    private static final float YA = 3.0F * Y1 - 3.0F * Y2 + 1.0F;
    private static final float YB = -6.0F * Y1 + 3.0F * Y2;
    private static final float YC = 3.0F * Y1;

    private NativeSunAngle() {
    }

    /** Sun angle in radians for a level without fixed time, as native DaylightDetectorBlock reads it. */
    public static float radians(Level level) {
        long t = level.getDayTime();
        float progress = (float) Math.floorMod(t - 6000L, 24000L) / 24000.0F;
        float degrees = 360.0F * ease(progress);
        return degrees * (float) (Math.PI / 180.0);
    }

    public static float ease(float x) {
        return sample(YA, YB, YC, solveT(x));
    }

    private static float sample(float a, float b, float c, float t) {
        return ((a * t + b) * t + c) * t;
    }

    private static float gradient(float a, float b, float c, float t) {
        return (3.0F * a * t + 2.0F * b) * t + c;
    }

    private static float solveT(float x) {
        float t = x;
        for (int i = 0; i < 4; i++) {
            float error = sample(XA, XB, XC, t) - x;
            if (Math.abs(error) < 1.0E-5F) {
                return t;
            }
            float grad = gradient(XA, XB, XC, t);
            if (grad < 1.0E-5F) {
                break;
            }
            t -= Mth.clamp(error / grad, -0.25F, 0.25F);
        }
        float t0 = 0.0F;
        float t1 = 1.0F;
        for (; t0 < t1; t = (t1 + t0) / 2.0F) {
            float error = sample(XA, XB, XC, t) - x;
            if (Math.abs(error) < 1.0E-5F) {
                return t;
            }
            if (error < 0.0F) {
                t0 = t;
            } else {
                t1 = t;
            }
        }
        return t;
    }
}
