package com.coolfreeze23.vbparity.rentity;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.PositionalRandomFactory;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.PlayLevelSoundEvent;
import net.neoforged.neoforge.event.VanillaGameEvent;

/** Helpers for the residual entity tests. */
final class RTest {
    private RTest() {
    }

    static void check(boolean condition, String message) {
        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }

    static void near(double expected, double actual, double tolerance, String what) {
        check(Math.abs(expected - actual) <= tolerance, what + ": expected " + expected + " but was " + actual);
    }

    static <R> R withSwitch(ModConfigSpec.BooleanValue sw, boolean value, Supplier<R> body) {
        boolean old = sw.get();
        sw.set(value);
        try {
            return body.get();
        } finally {
            sw.set(old);
        }
    }

    static void withSwitch(ModConfigSpec.BooleanValue sw, boolean value, Runnable body) {
        withSwitch(sw, value, () -> {
            body.run();
            return null;
        });
    }

    static Field field(Class<?> owner, String name) {
        try {
            Field f = owner.getDeclaredField(name);
            f.setAccessible(true);
            return f;
        } catch (ReflectiveOperationException e) {
            throw new GameTestAssertException("reflection: " + e);
        }
    }

    static Object get(Object target, Class<?> owner, String name) {
        try {
            return field(owner, name).get(target);
        } catch (ReflectiveOperationException e) {
            throw new GameTestAssertException("reflection: " + e);
        }
    }

    static void set(Object target, Class<?> owner, String name, Object value) {
        try {
            field(owner, name).set(target, value);
        } catch (ReflectiveOperationException e) {
            throw new GameTestAssertException("reflection: " + e);
        }
    }

    static Object invoke(Object target, Class<?> owner, String name, Class<?>[] types, Object... args) {
        try {
            Method m = owner.getDeclaredMethod(name, types);
            m.setAccessible(true);
            return m.invoke(target, args);
        } catch (java.lang.reflect.InvocationTargetException e) {
            if (e.getCause() instanceof RuntimeException re) {
                throw re;
            }
            throw new GameTestAssertException("invoke " + name + ": " + e.getCause());
        } catch (ReflectiveOperationException e) {
            throw new GameTestAssertException("reflection: " + e);
        }
    }

    static void setEntityRandom(Entity entity, RandomSource random) {
        set(entity, Entity.class, "random", random);
    }

    static void withLevelRandom(Level level, RandomSource random, Runnable action) {
        Object old = get(level, Level.class, "random");
        set(level, Level.class, "random", random);
        try {
            action.run();
        } finally {
            set(level, Level.class, "random", old);
        }
    }

    /** A survival player that is in level.players(); removed before the timeout. */
    static ServerPlayer player(GameTestHelper helper, Vec3 relativePos, int timeoutTicks) {
        ServerLevel level = helper.getLevel();
        CommonListenerCookie cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "rentity-test"), false);
        ServerPlayer player = new ServerPlayer(level.getServer(), level, cookie.gameProfile(), cookie.clientInformation());
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        try {
            level.getServer().getPlayerList().placeNewPlayer(connection, player, cookie);
            player.setGameMode(GameType.SURVIVAL);
            Vec3 pos = helper.absoluteVec(relativePos);
            player.teleportTo(level, pos.x, pos.y, pos.z, 0.0F, 0.0F);
        } catch (Throwable t) {
            remove(player);
            throw t;
        }
        helper.runAtTickTime(timeoutTicks - 2, () -> remove(player));
        return player;
    }

    static void remove(ServerPlayer player) {
        if (!player.isRemoved() || player.server.getPlayerList().getPlayer(player.getUUID()) != null) {
            player.server.getPlayerList().remove(player);
        }
    }

    /** A random that counts its draws. */
    static final class CountingRandom implements RandomSource {
        private final RandomSource delegate;
        final List<String> calls = new ArrayList<>();

        CountingRandom(long seed) {
            this.delegate = new LegacyRandomSource(seed);
        }

        int count() {
            return this.calls.size();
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
            this.calls.add("i");
            return this.delegate.nextInt();
        }

        @Override
        public int nextInt(int bound) {
            this.calls.add("i" + bound);
            return this.delegate.nextInt(bound);
        }

        @Override
        public long nextLong() {
            this.calls.add("l");
            return this.delegate.nextLong();
        }

        @Override
        public boolean nextBoolean() {
            this.calls.add("b");
            return this.delegate.nextBoolean();
        }

        @Override
        public float nextFloat() {
            this.calls.add("f");
            return this.delegate.nextFloat();
        }

        @Override
        public double nextDouble() {
            this.calls.add("d");
            return this.delegate.nextDouble();
        }

        @Override
        public double nextGaussian() {
            this.calls.add("g");
            return this.delegate.nextGaussian();
        }
    }

    // ------------------------------------------------------------------ sounds and game events on the server

    private static final List<Object[]> SOUNDS = new ArrayList<>();
    private static final List<Object[]> EVENTS = new ArrayList<>();
    private static boolean registered;

    static synchronized void listen() {
        if (registered) {
            return;
        }
        registered = true;
        NeoForge.EVENT_BUS.addListener((PlayLevelSoundEvent.AtPosition event) -> {
            if (!event.getLevel().isClientSide() && event.getSound() != null) {
                synchronized (SOUNDS) {
                    SOUNDS.add(new Object[] {event.getSound().value(), event.getPosition()});
                }
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayLevelSoundEvent.AtEntity event) -> {
            if (!event.getLevel().isClientSide() && event.getSound() != null) {
                synchronized (SOUNDS) {
                    SOUNDS.add(new Object[] {event.getSound().value(), event.getEntity().position()});
                }
            }
        });
        listenJoins();
        NeoForge.EVENT_BUS.addListener((VanillaGameEvent e) -> {
            if (!e.getLevel().isClientSide()) {
                synchronized (EVENTS) {
                    EVENTS.add(new Object[] {e.getVanillaEvent(), e.getEventPosition(), e.getCause()});
                }
            }
        });
    }

    private static final java.util.Map<UUID, Entity> JOINED = new java.util.concurrent.ConcurrentHashMap<>();
    private static boolean joinRegistered;

    /** Entities that joined a level, by UUID (records only while a test asks). */
    static synchronized void listenJoins() {
        if (!joinRegistered) {
            joinRegistered = true;
            NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.EntityJoinLevelEvent e) -> {
                if (!e.getLevel().isClientSide()) {
                    JOINED.put(e.getEntity().getUUID(), e.getEntity());
                }
            });
        }
    }

    static Entity joined(UUID id) {
        return JOINED.remove(id);
    }

    static AABB bounds(GameTestHelper helper) {
        BlockPos origin = helper.absolutePos(BlockPos.ZERO);
        return new AABB(origin).inflate(32.0);
    }

    static int sounds(GameTestHelper helper, SoundEvent sound, Vec3 center, double radius) {
        AABB box = new AABB(center, center).inflate(radius);
        int n = 0;
        synchronized (SOUNDS) {
            for (Object[] s : SOUNDS) {
                if (s[0] == sound && box.contains((Vec3) s[1])) {
                    n++;
                }
            }
        }
        return n;
    }

    static int events(Holder<GameEvent> event, Entity cause) {
        int n = 0;
        synchronized (EVENTS) {
            for (Object[] e : EVENTS) {
                @SuppressWarnings("unchecked")
                Holder<GameEvent> h = (Holder<GameEvent>) e[0];
                if (h.is(event.unwrapKey().orElseThrow()) && e[2] == cause) {
                    n++;
                }
            }
        }
        return n;
    }

    /** The float value of the last nextFloat() drawn by a LegacyRandomSource (from its current seed). */
    static float lastFloat(RandomSource random) {
        long seed = seedOf(random);
        return (int) (seed >> 24) * 5.9604645E-8F;
    }

    static long seedOf(RandomSource random) {
        java.util.concurrent.atomic.AtomicLong seed = (java.util.concurrent.atomic.AtomicLong) get(random, LegacyRandomSource.class, "seed");
        return seed.get();
    }

    /** The LCG step backwards. */
    static long previousSeed(long seed) {
        return ((seed - 11L) * 0xDFE05BCB1365L) & ((1L << 48) - 1);
    }

    /** nextInt(bound) as LegacyRandomSource draws it from the seed after the draw (no rejection retried). */
    static int intFromSeed(long seedAfter, int bound) {
        int bits = (int) (seedAfter >>> 17);
        if ((bound & -bound) == bound) {
            return (int) ((long) bound * (long) bits >> 31);
        }
        return bits % bound;
    }
}
