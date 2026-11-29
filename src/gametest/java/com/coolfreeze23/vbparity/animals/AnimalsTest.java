package com.coolfreeze23.vbparity.animals;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.neoforged.neoforge.common.ModConfigSpec;

/** Shared helpers for the vanilla/animals GameTests. */
public final class AnimalsTest {
    private AnimalsTest() {
    }

    public static void check(boolean condition, String message) {
        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }

    /** Runs {@code body} with the switch set to {@code on}, then restores it. Keep the body synchronous. */
    public static <R> R with(ModConfigSpec.BooleanValue sw, boolean on, Supplier<R> body) {
        boolean previous = sw.get();
        sw.set(on);
        try {
            return body.get();
        } finally {
            sw.set(previous);
        }
    }

    public static void run(ModConfigSpec.BooleanValue sw, boolean on, Runnable body) {
        with(sw, on, () -> {
            body.run();
            return null;
        });
    }

    /** Reads a declared field of {@code owner} (or a superclass named by {@code owner}). */
    public static Object get(Object target, Class<?> owner, String name) {
        try {
            Field f = owner.getDeclaredField(name);
            f.setAccessible(true);
            return f.get(target);
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException(e);
        }
    }

    public static void set(Object target, Class<?> owner, String name, Object value) {
        try {
            Field f = owner.getDeclaredField(name);
            f.setAccessible(true);
            f.set(target, value);
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException(e);
        }
    }

    public static Object call(Object target, Class<?> owner, String name, Class<?>[] types, Object... args) {
        try {
            Method m = owner.getDeclaredMethod(name, types);
            m.setAccessible(true);
            return m.invoke(target, args);
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException(e);
        }
    }

    /** A random that records every nextInt bound; nextInt returns {@code intValue} clamped below the bound. */
    public static final class RecordingRandom extends LegacyRandomSource {
        public final List<Integer> bounds = new ArrayList<>();
        private final int intValue;
        private final boolean booleanValue;

        public RecordingRandom(long seed, int intValue, boolean booleanValue) {
            super(seed);
            this.intValue = intValue;
            this.booleanValue = booleanValue;
        }

        @Override
        public int nextInt(int bound) {
            this.bounds.add(bound);
            return this.intValue < 0 ? super.nextInt(bound) : this.intValue;
        }

        @Override
        public boolean nextBoolean() {
            return this.booleanValue;
        }
    }
}
