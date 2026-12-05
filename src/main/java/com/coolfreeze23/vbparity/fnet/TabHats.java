package com.coolfreeze23.vbparity.fnet;

import com.coolfreeze23.vbparity.VBParity;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import io.netty.buffer.ByteBuf;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.PlayerModelPart;

/**
 * FIN-SERVER-34 / FIN-CLIENTUI-03 (b): the current game's {@code PlayerInfo.showHat}, kept up to date by
 * {@code ClientboundPlayerInfoUpdatePacket.Action.UPDATE_HAT}. 1.21.1 draws the tab-list hat layer only for players whose
 * entity is loaded nearby. The server sends {@code vbparity:player_hat} (UUID + shown) to clients with this mod: every
 * online player's flag when one joins, the joiner's flag to everyone, and a player's flag whenever its hat setting
 * changes. The client draws the hat from that flag; without it, the 1.21.1 reading stays.
 */
public final class TabHats {
    private static final Map<UUID, Boolean> CLIENT_HATS = new ConcurrentHashMap<>();

    private TabHats() {
    }

    public record Payload(UUID player, boolean shown) implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<Payload> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(VBParity.MOD_ID, "player_hat"));
        public static final StreamCodec<ByteBuf, Payload> STREAM_CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC, Payload::player,
            ByteBufCodecs.BOOL, Payload::shown,
            Payload::new);

        @Override
        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public static boolean on() {
        return ParityConfig.on(ParityConfig.NATIVE_TAB_HAT);
    }

    public static Payload payload(ServerPlayer player) {
        return new Payload(player.getUUID(), player.isModelPartShown(PlayerModelPart.HAT));
    }

    private static void send(ServerPlayer to, Payload payload) {
        if (to.connection != null && to.connection.hasChannel(Payload.TYPE)) {
            to.connection.send(payload);
        }
    }

    /** Native UPDATE_HAT broadcast after a skin-part change. */
    public static void broadcast(ServerPlayer player) {
        if (!on()) {
            return;
        }
        Payload payload = payload(player);
        for (ServerPlayer other : player.server.getPlayerList().getPlayers()) {
            send(other, payload);
        }
    }

    /** Native: the initial player-info entries carry UPDATE_HAT, both ways. */
    public static void onJoin(ServerPlayer joined) {
        if (!on()) {
            return;
        }
        Payload own = payload(joined);
        for (ServerPlayer other : joined.server.getPlayerList().getPlayers()) {
            send(joined, payload(other));
            if (other != joined) {
                send(other, own);
            }
        }
    }

    // ---- client ----

    public static void receive(Payload payload) {
        CLIENT_HATS.put(payload.player(), payload.shown());
    }

    public static void clearClient() {
        CLIENT_HATS.clear();
    }

    /** Client: the hat flag to draw for a tab-list entry, or {@code fallback} (1.21.1) when the server sent none. */
    public static boolean shown(UUID player, boolean fallback) {
        if (!on()) {
            return fallback;
        }
        Boolean shown = CLIENT_HATS.get(player);
        return shown != null ? shown : fallback;
    }
}
