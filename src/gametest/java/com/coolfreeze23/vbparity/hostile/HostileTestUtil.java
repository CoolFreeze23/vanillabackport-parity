package com.coolfreeze23.vbparity.hostile;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import net.minecraft.core.Holder;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.ModConfigSpec;

/** Shared helpers for the hostile-mob parity GameTests. */
final class HostileTestUtil {
    private HostileTestUtil() {
    }

    static void check(boolean condition, String message) {
        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }

    /** Runs {@code body} with a parity switch set to {@code value}, then restores it. */
    static <R> R sw(ModConfigSpec.BooleanValue sw, boolean value, Supplier<R> body) {
        boolean previous = sw.get();
        sw.set(value);
        try {
            return body.get();
        } finally {
            sw.set(previous);
        }
    }

    static void sw(ModConfigSpec.BooleanValue sw, boolean value, Runnable body) {
        sw(sw, value, () -> {
            body.run();
            return null;
        });
    }

    static <R> R withDifficulty(MinecraftServer server, Difficulty difficulty, Supplier<R> body) {
        Difficulty previous = server.getWorldData().getDifficulty();
        server.setDifficulty(difficulty, true);
        try {
            return body.get();
        } finally {
            server.setDifficulty(previous, true);
        }
    }

    static <R> R withRule(MinecraftServer server, GameRules.Key<GameRules.BooleanValue> key, boolean value, Supplier<R> body) {
        GameRules.BooleanValue rule = server.getGameRules().getRule(key);
        boolean previous = rule.get();
        rule.set(value, server);
        try {
            return body.get();
        } finally {
            rule.set(previous, server);
        }
    }

    // ------------------------------------------------------------------ reflection

    private static Field field(Class<?> type, String name) {
        for (Class<?> c = type; c != null; c = c.getSuperclass()) {
            try {
                Field f = c.getDeclaredField(name);
                f.setAccessible(true);
                return f;
            } catch (NoSuchFieldException ignored) {
            }
        }
        throw new GameTestAssertException("no field " + name + " on " + type);
    }

    @SuppressWarnings("unchecked")
    static <T> T get(Object target, String name) {
        try {
            return (T) field(target.getClass(), name).get(target);
        } catch (IllegalAccessException e) {
            throw new GameTestAssertException("reflection: " + e);
        }
    }

    static void set(Object target, String name, Object value) {
        try {
            field(target.getClass(), name).set(target, value);
        } catch (IllegalAccessException e) {
            throw new GameTestAssertException("reflection: " + e);
        }
    }

    static void setOn(Class<?> owner, Object target, String name, Object value) {
        try {
            field(owner, name).set(target, value);
        } catch (IllegalAccessException e) {
            throw new GameTestAssertException("reflection: " + e);
        }
    }

    @SuppressWarnings("unchecked")
    static <T> T call(Class<?> owner, Object target, String name, Class<?>[] types, Object... args) {
        for (Class<?> c = owner; c != null; c = c.getSuperclass()) {
            try {
                Method m = c.getDeclaredMethod(name, types);
                m.setAccessible(true);
                return (T) m.invoke(target, args);
            } catch (NoSuchMethodException ignored) {
            } catch (InvocationTargetException e) {
                if (e.getCause() instanceof RuntimeException re) {
                    throw re;
                }
                throw new GameTestAssertException("call " + name + ": " + e.getCause());
            } catch (IllegalAccessException e) {
                throw new GameTestAssertException("reflection: " + e);
            }
        }
        throw new GameTestAssertException("no method " + name + " on " + owner);
    }

    static Class<?>[] types(Class<?>... types) {
        return types;
    }

    /** An interface proxy that forwards to {@code delegate} except for the named methods. */
    @SuppressWarnings("unchecked")
    static <T> T proxy(Class<T> iface, Object delegate, Map<String, Function<Object[], Object>> overrides) {
        InvocationHandler handler = (p, method, args) -> {
            Function<Object[], Object> override = overrides.get(method.getName());
            if (override != null) {
                return override.apply(args);
            }
            try {
                return method.invoke(delegate, args);
            } catch (InvocationTargetException e) {
                throw e.getCause();
            }
        };
        return (T) Proxy.newProxyInstance(iface.getClassLoader(), new Class<?>[] {iface}, handler);
    }

    /** Temporarily gives a holder one more tag (restored before returning), so a tag-reading code path can be seen. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    static <T> void withTag(Holder.Reference<T> holder, TagKey<T> tag, Runnable body) {
        Set<TagKey<T>> previous = holder.tags().collect(Collectors.toSet());
        List<TagKey<T>> extended = new ArrayList<>(previous);
        extended.add(tag);
        try {
            Method bind = Holder.Reference.class.getDeclaredMethod("bindTags", Collection.class);
            bind.setAccessible(true);
            bind.invoke(holder, extended);
            try {
                body.run();
            } finally {
                bind.invoke(holder, new ArrayList<>(previous));
            }
        } catch (ReflectiveOperationException e) {
            throw new GameTestAssertException("reflection: " + e);
        }
    }

    // ------------------------------------------------------------------ randoms

    /** Records every call; floats can be fixed. */
    static final class RecordingRandom extends LegacyRandomSource {
        final List<String> calls = new ArrayList<>();
        final float fixedFloat;

        RecordingRandom(long seed, float fixedFloat) {
            super(seed);
            this.fixedFloat = fixedFloat;
        }

        @Override
        public int nextInt(int bound) {
            this.calls.add("int:" + bound);
            return super.nextInt(bound);
        }

        @Override
        public float nextFloat() {
            this.calls.add("float");
            return this.fixedFloat >= 0.0F ? this.fixedFloat : super.nextFloat();
        }

        @Override
        public double nextDouble() {
            this.calls.add("double");
            return super.nextDouble();
        }

        @Override
        public boolean nextBoolean() {
            this.calls.add("boolean");
            return super.nextBoolean();
        }

        long count(String call) {
            return this.calls.stream().filter(call::equals).count();
        }
    }

    /** Swaps the level's random for {@code body}; the swap is undone before returning (same tick, no other test sees it). */
    static <R> R withLevelRandom(ServerLevel level, net.minecraft.util.RandomSource random, Supplier<R> body) {
        Object previous = get(level, "random");
        setOn(net.minecraft.world.level.Level.class, level, "random", random);
        try {
            return body.get();
        } finally {
            setOn(net.minecraft.world.level.Level.class, level, "random", previous);
        }
    }

    // ------------------------------------------------------------------ players

    /** A survival mock player in level.players(). */
    static ServerPlayer survival(GameTestHelper helper, Vec3 relativePos) {
        ServerLevel level = helper.getLevel();
        CommonListenerCookie cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "hostile-test"), false);
        ServerPlayer player = new ServerPlayer(level.getServer(), level, cookie.gameProfile(), cookie.clientInformation());
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        level.getServer().getPlayerList().placeNewPlayer(connection, player, cookie);
        player.setGameMode(GameType.SURVIVAL);
        Vec3 pos = helper.absoluteVec(relativePos);
        player.teleportTo(level, pos.x, pos.y, pos.z, 0.0F, 0.0F);
        return player;
    }

    static void remove(ServerPlayer player) {
        if (!player.isRemoved()) {
            player.server.getPlayerList().remove(player);
        }
    }

    static Map<String, Function<Object[], Object>> overrides(Object... pairs) {
        Map<String, Function<Object[], Object>> map = new java.util.HashMap<>();
        for (int i = 0; i < pairs.length; i += 2) {
            Object value = pairs[i + 1];
            map.put((String) pairs[i], value instanceof Function<?, ?> f ? (Function<Object[], Object>) f : args -> value);
        }
        return map;
    }
}
