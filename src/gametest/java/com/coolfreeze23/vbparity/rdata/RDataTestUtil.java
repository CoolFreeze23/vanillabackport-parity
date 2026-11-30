package com.coolfreeze23.vbparity.rdata;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.common.ModConfigSpec;

/** Shared helpers of the residual data-code GameTests. */
final class RDataTestUtil {
    private RDataTestUtil() {
    }

    static void withSwitch(ModConfigSpec.BooleanValue sw, boolean value, Runnable body) {
        boolean previous = sw.get();
        sw.set(value);
        try {
            body.run();
        } finally {
            sw.set(previous);
        }
    }

    static <T> T withSwitch(ModConfigSpec.BooleanValue sw, boolean value, java.util.function.Supplier<T> body) {
        boolean previous = sw.get();
        sw.set(value);
        try {
            return body.get();
        } finally {
            sw.set(previous);
        }
    }

    static Object get(Object target, Class<?> owner, String name) {
        try {
            Field f = owner.getDeclaredField(name);
            f.setAccessible(true);
            return f.get(target);
        } catch (ReflectiveOperationException e) {
            throw new GameTestAssertException("reflection " + owner.getSimpleName() + "." + name + ": " + e);
        }
    }

    static void set(Object target, Class<?> owner, String name, Object value) {
        try {
            Field f = owner.getDeclaredField(name);
            f.setAccessible(true);
            f.set(target, value);
        } catch (ReflectiveOperationException e) {
            throw new GameTestAssertException("reflection " + owner.getSimpleName() + "." + name + ": " + e);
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
            throw new GameTestAssertException("reflection " + name + ": " + e);
        }
    }

    /** A survival server player with its own embedded channel, so the packets sent to it can be read back. */
    record TestPlayer(ServerPlayer player, EmbeddedChannel channel) {
        List<Object> drain() {
            List<Object> out = new ArrayList<>();
            Object o;
            while ((o = this.channel.readOutbound()) != null) {
                out.add(o);
            }
            return out;
        }

        void remove() {
            if (!this.player.isRemoved()) {
                this.player.server.getPlayerList().remove(this.player);
            }
        }
    }

    static TestPlayer player(GameTestHelper helper, String name) {
        ServerLevel level = helper.getLevel();
        CommonListenerCookie cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), name), false);
        ServerPlayer player = new ServerPlayer(level.getServer(), level, cookie.gameProfile(), cookie.clientInformation());
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        EmbeddedChannel channel = new EmbeddedChannel(connection);
        level.getServer().getPlayerList().placeNewPlayer(connection, player, cookie);
        player.setGameMode(GameType.SURVIVAL);
        return new TestPlayer(player, channel);
    }

    /**
     * The level as a WorldGenLevel whose {@code *_WG} heightmaps follow the blocks placed so far, as a proto chunk's do
     * while features generate (a full chunk keeps its world-generation heightmaps frozen).
     */
    static WorldGenLevel liveWorldgenHeights(ServerLevel level) {
        return (WorldGenLevel) Proxy.newProxyInstance(WorldGenLevel.class.getClassLoader(), new Class<?>[]{WorldGenLevel.class}, (proxy, method, args) -> {
            if (method.getName().equals("getHeight") && args != null && args.length == 3 && args[0] instanceof Heightmap.Types type
                && (type == Heightmap.Types.OCEAN_FLOOR_WG || type == Heightmap.Types.WORLD_SURFACE_WG)) {
                int x = (Integer) args[1];
                int z = (Integer) args[2];
                BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
                for (int y = level.getMaxBuildHeight() - 1; y >= level.getMinBuildHeight(); y--) {
                    BlockState state = level.getBlockState(p.set(x, y, z));
                    if (type.isOpaque().test(state)) {
                        return y + 1;
                    }
                }
                return level.getMinBuildHeight();
            }
            try {
                return method.invoke(level, args);
            } catch (java.lang.reflect.InvocationTargetException e) {
                throw e.getCause();
            }
        });
    }
}
