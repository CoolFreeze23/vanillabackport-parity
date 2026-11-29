package com.coolfreeze23.vbparity.systems.time;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.nbt.CompoundTag;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.border.WorldBorder;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * SYS-21: the native world border moves on game ticks. 1.21.1's moving border measures its lerp in milliseconds of
 * wall-clock time; with {@code native_worldborder} on, a border that starts moving counts its lerp in game ticks instead
 * (native WorldBorder.MovingBorderExtent: one step per {@code WorldBorder.tick()}, which the server and client only run
 * while the tick rate runs normally), and its warning time is in ticks.
 * <p>
 * The client learns which unit the server uses from the {@code vbparity:border_ticks} payload, sent right before the
 * border is initialised for a player; a client that never receives it keeps the 1.21.1 millisecond behaviour.
 * <p>
 * Saves: level.dat keeps the 1.21.1 keys in their 1.21.1 units ({@code BorderWarningTime} seconds,
 * {@code BorderSizeLerpTime} milliseconds), so a world opened without the add-on still behaves, and adds
 * {@code BorderWarningTimeTicks} / {@code BorderSizeLerpTimeTicks}. A world saved without these keys is upgraded the way
 * native WorldBorderWarningTimeFix / LegacyWorldBorderFix upgrade it: warning time times 20, lerp time copied as is.
 */
public final class WorldBorderTicks {
    public static final String WARNING_TICKS_KEY = "BorderWarningTimeTicks";
    public static final String LERP_TICKS_KEY = "BorderSizeLerpTimeTicks";
    /** Native WorldBorder.Settings.DEFAULT warning time (15 s). */
    public static final int NATIVE_DEFAULT_WARNING_TICKS = 300;

    /** Client side: the connected server counts border time in ticks. */
    private static volatile boolean clientTicks;

    private WorldBorderTicks() {
    }

    /** Duck interface on WorldBorder.MovingBorderExtent (render interpolation, client slice). */
    public interface ExtentDuck {
        boolean vbp$ticksMode();

        /** Native MovingBorderExtent.previousSize: the size before the last tick's update. */
        double vbp$previousSize();
    }

    /** Duck interface on WorldBorder. */
    public interface BorderDuck {
        void vbp$setClientSide(boolean clientSide);

        boolean vbp$isClientSide();
    }

    public static boolean serverTicks() {
        try {
            return ParityConfig.NATIVE_WORLDBORDER.get();
        } catch (IllegalStateException notLoaded) {
            return true;
        }
    }

    public static boolean clientTicks() {
        return clientTicks;
    }

    public static void setClientTicks(boolean ticks) {
        clientTicks = ticks;
    }

    /** Whether a border (server or client copy) currently measures time in ticks. */
    public static boolean ticksMode(WorldBorder border) {
        return border instanceof BorderDuck duck && duck.vbp$isClientSide() ? clientTicks : serverTicks();
    }

    public static void lerpInTicks(WorldBorder border, double from, double to, long ticks) {
        border.lerpSizeBetween(from, to, ticks);
    }

    /** Converts a loaded settings value pair to ticks (see class doc). */
    public static int warningTicks(CompoundTag tag, int legacySeconds) {
        return tag != null && tag.contains(WARNING_TICKS_KEY) ? tag.getInt(WARNING_TICKS_KEY) : legacySeconds * 20;
    }

    public static long lerpTicks(CompoundTag tag, long legacyValue) {
        return tag != null && tag.contains(LERP_TICKS_KEY) ? tag.getLong(LERP_TICKS_KEY) : legacyValue;
    }

    /** Writes the 1.21.1 keys in 1.21.1 units and the tick keys, for settings measured in ticks. */
    public static void writeTicks(CompoundTag tag, int warningTicks, long lerpTicks) {
        tag.putDouble("BorderWarningTime", Math.round(warningTicks / 20.0));
        tag.putLong("BorderSizeLerpTime", lerpTicks * 50L);
        tag.putInt(WARNING_TICKS_KEY, warningTicks);
        tag.putLong(LERP_TICKS_KEY, lerpTicks);
    }

    public record ModePayload(boolean ticks) implements CustomPacketPayload {
        public static final Type<ModePayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("vbparity", "border_ticks"));
        public static final StreamCodec<ByteBuf, ModePayload> STREAM_CODEC = ByteBufCodecs.BOOL.map(ModePayload::new, ModePayload::ticks);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public static void sendMode(ServerPlayer player) {
        if (player.connection != null && player.connection.hasChannel(ModePayload.TYPE)) {
            PacketDistributor.sendToPlayer(player, new ModePayload(serverTicks()));
        }
    }
}
