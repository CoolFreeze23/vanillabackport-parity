package com.coolfreeze23.vbparity.vblocks;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.function.Supplier;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.PositionalRandomFactory;
import net.neoforged.neoforge.common.ModConfigSpec;

/** Shared helpers for the vblocks GameTests. */
final class VBlocksTestUtil {
    static final String T = "vblocks_box";

    private VBlocksTestUtil() {
    }

    static void check(boolean condition, String message) {
        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }

    /** Runs {@code body} with a parity switch set to {@code value}, then restores it. */
    static <R> R withSwitch(ModConfigSpec.BooleanValue sw, boolean value, Supplier<R> body) {
        boolean previous = sw.get();
        sw.set(value);
        try {
            return body.get();
        } finally {
            sw.set(previous);
        }
    }

    static void withSwitch(ModConfigSpec.BooleanValue sw, boolean value, Runnable body) {
        withSwitch(sw, value, () -> {
            body.run();
            return null;
        });
    }

    /** Replaces level.random (a final field) for the duration of {@code body}. */
    static <R> R withLevelRandom(Level level, RandomSource random, Supplier<R> body) {
        try {
            Field field = Level.class.getDeclaredField("random");
            field.setAccessible(true);
            Object previous = field.get(level);
            field.set(level, random);
            try {
                return body.get();
            } finally {
                field.set(level, previous);
            }
        } catch (ReflectiveOperationException e) {
            throw new GameTestAssertException("cannot swap level.random: " + e);
        }
    }

    static Object invoke(Class<?> owner, Object target, String name, Class<?>[] types, Object... args) {
        try {
            Method method = owner.getDeclaredMethod(name, types);
            method.setAccessible(true);
            return method.invoke(target, args);
        } catch (java.lang.reflect.InvocationTargetException e) {
            Throwable cause = e.getCause();
            if (cause instanceof RuntimeException runtime) {
                throw runtime;
            }
            throw new GameTestAssertException("invoke " + name + ": " + cause);
        } catch (ReflectiveOperationException e) {
            throw new GameTestAssertException("invoke " + name + ": " + e);
        }
    }

    static Object field(Class<?> owner, Object target, String name) {
        try {
            Field field = owner.getDeclaredField(name);
            field.setAccessible(true);
            return field.get(target);
        } catch (ReflectiveOperationException e) {
            throw new GameTestAssertException("field " + name + ": " + e);
        }
    }

    /** A random that counts its draws and can return queued ints (otherwise it delegates to a seeded source). */
    static final class CountingRandom implements RandomSource {
        private final RandomSource delegate = new LegacyRandomSource(1234L);
        private final Deque<Integer> queuedInts = new ArrayDeque<>();
        int ints;
        int floats;
        int doubles;
        boolean zero;

        CountingRandom queue(int... values) {
            for (int v : values) {
                this.queuedInts.add(v);
            }
            return this;
        }

        CountingRandom zero() {
            this.zero = true;
            return this;
        }

        int draws() {
            return this.ints + this.floats + this.doubles;
        }

        @Override
        public RandomSource fork() {
            return this.delegate.fork();
        }

        @Override
        public PositionalRandomFactory forkPositional() {
            return this.delegate.forkPositional();
        }

        @Override
        public void setSeed(long seed) {
            this.delegate.setSeed(seed);
        }

        @Override
        public int nextInt() {
            this.ints++;
            return this.zero ? 0 : this.delegate.nextInt();
        }

        @Override
        public int nextInt(int bound) {
            this.ints++;
            Integer queued = this.queuedInts.poll();
            if (queued != null) {
                return queued;
            }
            return this.zero ? 0 : this.delegate.nextInt(bound);
        }

        @Override
        public long nextLong() {
            return this.delegate.nextLong();
        }

        @Override
        public boolean nextBoolean() {
            this.ints++;
            return !this.zero && this.delegate.nextBoolean();
        }

        @Override
        public float nextFloat() {
            this.floats++;
            return this.zero ? 0.0F : this.delegate.nextFloat();
        }

        @Override
        public double nextDouble() {
            this.doubles++;
            return this.zero ? 0.0 : this.delegate.nextDouble();
        }

        @Override
        public double nextGaussian() {
            this.doubles++;
            return this.zero ? 0.0 : this.delegate.nextGaussian();
        }
    }
}
