package com.coolfreeze23.vbparity.ldata;

import com.coolfreeze23.vbparity.VBParity;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import io.netty.buffer.ByteBuf;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

/**
 * DATA-A07: the current game's player input packet ({@code ServerboundPlayerInputPacket}) as an optional
 * {@code vbparity:player_input} payload. A client with this mod sends its key presses whenever they change (native
 * {@code LocalPlayer.tick}); the server keeps them per player (native {@code ServerPlayer.lastClientInput}, not saved, a
 * new player object after death starts empty) and the {@code input} entity predicate tests them. For a client without
 * the channel the predicate keeps the 1.21.1 reading (movement impulses, sneak and sprint state).
 */
public final class NativeInput {
    private static final Map<ServerPlayer, Keys> LAST_CLIENT_INPUT = new WeakHashMap<>();

    private NativeInput() {
    }

    /** Native {@code net.minecraft.world.entity.player.Input}: the seven keys, sent as one byte of flags. */
    public record Keys(boolean forward, boolean backward, boolean left, boolean right, boolean jump, boolean shift, boolean sprint) {
        public static final Keys EMPTY = new Keys(false, false, false, false, false, false, false);
        public static final StreamCodec<ByteBuf, Keys> STREAM_CODEC = StreamCodec.of(Keys::write, Keys::read);

        private static void write(ByteBuf out, Keys keys) {
            int flags = 0;
            flags |= keys.forward ? 1 : 0;
            flags |= keys.backward ? 2 : 0;
            flags |= keys.left ? 4 : 0;
            flags |= keys.right ? 8 : 0;
            flags |= keys.jump ? 16 : 0;
            flags |= keys.shift ? 32 : 0;
            flags |= keys.sprint ? 64 : 0;
            out.writeByte(flags);
        }

        private static Keys read(ByteBuf in) {
            byte flags = in.readByte();
            return new Keys((flags & 1) != 0, (flags & 2) != 0, (flags & 4) != 0, (flags & 8) != 0, (flags & 16) != 0, (flags & 32) != 0, (flags & 64) != 0);
        }
    }

    public record Payload(Keys keys) implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<Payload> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(VBParity.MOD_ID, "player_input"));
        public static final StreamCodec<ByteBuf, Payload> STREAM_CODEC = Keys.STREAM_CODEC.map(Payload::new, Payload::keys);

        @Override
        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Server side of the payload: native {@code handlePlayerInput} records the input. */
    public static void receive(ServerPlayer player, Keys keys) {
        synchronized (LAST_CLIENT_INPUT) {
            LAST_CLIENT_INPUT.put(player, keys);
        }
        // FIN-SERVER-31: native handlePlayerInput counts key input of a loaded client as activity
        if (ParityConfig.on(ParityConfig.NATIVE_IDLE_ACTIVITY) && player.connection != null
            && com.coolfreeze23.vbparity.systems.core.ClientLoaded.hasClientLoaded(player.connection)) {
            player.resetLastActionTime();
        }
    }

    /**
     * The player's last client input as native keeps it, or null when the 1.21.1 reading applies (switch off, or the
     * client has no channel for it). A client with the channel that has not sent yet reads {@link Keys#EMPTY}.
     */
    @Nullable
    public static Keys lastClientInput(ServerPlayer player) {
        if (!ParityConfig.on(ParityConfig.NATIVE_INPUT_PREDICATE)) {
            return null;
        }
        Keys keys;
        synchronized (LAST_CLIENT_INPUT) {
            keys = LAST_CLIENT_INPUT.get(player);
        }
        if (keys != null) {
            return keys;
        }
        return player.connection != null && player.connection.hasChannel(Payload.TYPE) ? Keys.EMPTY : null;
    }

    /** One key of native {@code InputPredicate}, or null when the 1.21.1 reading applies. */
    @Nullable
    public static Boolean key(ServerPlayer player, String key) {
        Keys keys = lastClientInput(player);
        if (keys == null) {
            return null;
        }
        return switch (key) {
            case "forward" -> keys.forward();
            case "backward" -> keys.backward();
            case "left" -> keys.left();
            case "right" -> keys.right();
            case "jump" -> keys.jump();
            case "sneak" -> keys.shift();
            case "sprint" -> keys.sprint();
            default -> null;
        };
    }
}
