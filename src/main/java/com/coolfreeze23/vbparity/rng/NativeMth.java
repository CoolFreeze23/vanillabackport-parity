package com.coolfreeze23.vbparity.rng;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;

/**
 * AI-SLF-D2: the current game's trig. Its Mth.sin/cos take a double: the table index is
 * {@code (int)((long)(x * 10430.378350470453) & 65535)} and the table holds {@code (float)Math.sin(i / 10430.378350470453)}.
 * 1.21.1 takes a float and indexes with {@code (int)(x * 10430.378F) & 65535}, so some angles land one table step away.
 * The vector helpers below are the current game's Vec3/Entity methods built on that trig. They are used only in the
 * code paths of the content VanillaBackport adds (and the add-on's own ports), where the current game computes them.
 */
public final class NativeMth {
    private static final float[] SIN = new float[65536];

    static {
        for (int i = 0; i < SIN.length; i++) {
            SIN[i] = (float) Math.sin(i / 10430.378350470453);
        }
    }

    private NativeMth() {
    }

    public static float sin(double x) {
        return SIN[(int) ((long) (x * 10430.378350470453) & 65535L)];
    }

    public static float cos(double x) {
        return SIN[(int) ((long) (x * 10430.378350470453 + 16384.0) & 65535L)];
    }

    /** Current game Vec3.xRot. */
    public static Vec3 xRot(Vec3 v, float radians) {
        float cos = cos(radians);
        float sin = sin(radians);
        return new Vec3(v.x, v.y * cos + v.z * sin, v.z * cos - v.y * sin);
    }

    /** Current game Vec3.yRot. */
    public static Vec3 yRot(Vec3 v, float radians) {
        float cos = cos(radians);
        float sin = sin(radians);
        return new Vec3(v.x * cos + v.z * sin, v.y, v.z * cos - v.x * sin);
    }

    /** Current game Vec3.zRot. */
    public static Vec3 zRot(Vec3 v, float radians) {
        float cos = cos(radians);
        float sin = sin(radians);
        return new Vec3(v.x * cos + v.y * sin, v.y * cos - v.x * sin, v.z);
    }

    /** Current game Vec3.directionFromRotation(rotX, rotY). */
    public static Vec3 directionFromRotation(float rotX, float rotY) {
        float yCos = cos(-rotY * (float) (Math.PI / 180.0) - (float) Math.PI);
        float ySin = sin(-rotY * (float) (Math.PI / 180.0) - (float) Math.PI);
        float xCos = -cos(-rotX * (float) (Math.PI / 180.0));
        float xSin = sin(-rotX * (float) (Math.PI / 180.0));
        return new Vec3(ySin * xCos, xSin, yCos * xCos);
    }

    /** Current game Entity.calculateViewVector. */
    public static Vec3 calculateViewVector(float xRot, float yRot) {
        float realXRot = xRot * (float) (Math.PI / 180.0);
        float realYRot = -yRot * (float) (Math.PI / 180.0);
        float yCos = cos(realYRot);
        float ySin = sin(realYRot);
        float xCos = cos(realXRot);
        float xSin = sin(realXRot);
        return new Vec3(ySin * xCos, -xSin, yCos * xCos);
    }

    /** Current game Entity.getLookAngle. */
    public static Vec3 lookAngle(Entity entity) {
        return calculateViewVector(entity.getXRot(), entity.getYRot());
    }

    /**
     * Current game Entity.getViewVector(a). Its view yaw interpolates with rotLerp (the short way round), the head yaw
     * for a LivingEntity; 1.21.1 uses a plain lerp. At a = 1 both read the current value.
     */
    public static Vec3 viewVector(Entity entity, float a) {
        float yRot;
        if (a == 1.0F) {
            yRot = entity.getViewYRot(1.0F);
        } else if (entity instanceof LivingEntity living) {
            yRot = Mth.rotLerp(a, living.yHeadRotO, living.yHeadRot);
        } else {
            yRot = Mth.rotLerp(a, entity.yRotO, entity.getYRot());
        }
        return calculateViewVector(entity.getViewXRot(a), yRot);
    }

    /** Current game Vec2.rotate (VB's Utilities.VectorUtils.rotate). */
    public static Vec2 rotate(Vec2 source, float angleRadians) {
        float cosine = cos(angleRadians);
        float sine = sin(angleRadians);
        return new Vec2(source.x * cosine - source.y * sine, source.y * cosine + source.x * sine);
    }
}
