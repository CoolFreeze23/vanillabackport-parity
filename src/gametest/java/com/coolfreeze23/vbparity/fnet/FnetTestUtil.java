package com.coolfreeze23.vbparity.fnet;

import com.coolfreeze23.vbparity.systems.core.ClientLoaded;
import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.ClientboundDisconnectPacket;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.ModConfigSpec;

/** Shared helpers of the final network-round tests. */
final class FnetTestUtil {
    private FnetTestUtil() {
    }

    static void check(boolean condition, String message) {
        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }

    static <R> R withSwitch(ModConfigSpec.BooleanValue sw, boolean value, Supplier<R> body) {
        boolean previous = sw.get();
        sw.set(value);
        try {
            return body.get();
        } finally {
            sw.set(previous);
        }
    }

    static Field field(Class<?> owner, String name) {
        try {
            Field f = owner.getDeclaredField(name);
            f.setAccessible(true);
            return f;
        } catch (ReflectiveOperationException e) {
            throw new GameTestAssertException("reflection " + owner.getSimpleName() + "." + name + ": " + e);
        }
    }

    static Object get(Object target, Class<?> owner, String name) {
        try {
            return field(owner, name).get(target);
        } catch (ReflectiveOperationException e) {
            throw new GameTestAssertException("reflection " + name + ": " + e);
        }
    }

    static void set(Object target, Class<?> owner, String name, Object value) {
        try {
            field(owner, name).set(target, value);
        } catch (ReflectiveOperationException e) {
            throw new GameTestAssertException("reflection " + name + ": " + e);
        }
    }

    static Object invoke(Object target, Class<?> owner, String name, Class<?>[] types, Object... args) {
        try {
            Method m = owner.getDeclaredMethod(name, types);
            m.setAccessible(true);
            return m.invoke(target, args);
        } catch (InvocationTargetException e) {
            if (e.getCause() instanceof RuntimeException re) {
                throw re;
            }
            throw new GameTestAssertException("invoke " + name + ": " + e.getCause());
        } catch (ReflectiveOperationException e) {
            throw new GameTestAssertException("reflection " + name + ": " + e);
        }
    }

    /** Clears the test's working box (relative 0..7 x 1..5 x 0..7) over a stone floor at relative y 0. */
    static void clearArea(GameTestHelper helper) {
        for (int x = 0; x < 8; x++) {
            for (int z = 0; z < 8; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
                for (int y = 1; y <= 5; y++) {
                    helper.setBlock(new BlockPos(x, y, z), Blocks.AIR);
                }
            }
        }
    }

    /** A survival player with its own embedded channel (its outbound packets can be read), already loaded. */
    record TestPlayer(ServerPlayer player, EmbeddedChannel channel) {
        List<Object> drain() {
            List<Object> out = new ArrayList<>();
            Object o;
            while ((o = this.channel.readOutbound()) != null) {
                out.add(o);
            }
            return out;
        }

        /** The current player (a respawn replaces the ServerPlayer of the connection). */
        ServerPlayer current() {
            return this.player.connection.player;
        }

        boolean disconnected(List<Object> sent) {
            return !this.player.connection.isAcceptingMessages() || sent.stream().anyMatch(p -> p instanceof ClientboundDisconnectPacket);
        }

        void remove() {
            ServerPlayer now = this.current();
            if (now.server.getPlayerList().getPlayer(now.getUUID()) != null) {
                now.server.getPlayerList().remove(now);
            }
        }
    }

    static TestPlayer player(GameTestHelper helper, String name, Vec3 relative) {
        ServerLevel level = helper.getLevel();
        CommonListenerCookie cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), name), false);
        ServerPlayer player = new ServerPlayer(level.getServer(), level, cookie.gameProfile(), cookie.clientInformation());
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        EmbeddedChannel channel = new EmbeddedChannel(connection);
        level.getServer().getPlayerList().placeNewPlayer(connection, player, cookie);
        player.setGameMode(GameType.SURVIVAL);
        Vec3 pos = helper.absoluteVec(relative);
        player.teleportTo(level, pos.x, pos.y, pos.z, 0.0F, 0.0F);
        clearTeleport(player);
        ((ClientLoaded.State) player.connection).vbp$markClientLoaded();
        TestPlayer test = new TestPlayer(player, channel);
        test.drain();
        return test;
    }

    /** Drops the pending teleport confirmation a teleport leaves behind (a real client confirms it at once). */
    static void clearTeleport(ServerPlayer player) {
        set(player.connection, net.minecraft.server.network.ServerGamePacketListenerImpl.class, "awaitingPositionFromClient", null);
    }

    static boolean hasSystemMessage(List<Object> sent, String key, boolean overlay) {
        for (Object packet : sent) {
            if (packet instanceof ClientboundSystemChatPacket chat && chat.overlay() == overlay && key(chat.content()).equals(key)) {
                return true;
            }
        }
        return false;
    }

    static String key(Component component) {
        return component.getContents() instanceof TranslatableContents translatable ? translatable.getKey() : "";
    }
}
