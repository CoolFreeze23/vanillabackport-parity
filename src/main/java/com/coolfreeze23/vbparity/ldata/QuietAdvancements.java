package com.coolfreeze23.vbparity.ldata;

import com.coolfreeze23.vbparity.VBParity;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.game.ClientboundUpdateAdvancementsPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

/**
 * DATA-A02: the current game's advancement update with {@code showAdvancements = false}. Native
 * {@code /advancement grant … everything} flushes its progress in a normal (non-reset) update packet whose flag tells
 * the client not to add toasts. 1.21.1's packet has no flag, so for a client with this mod the same update goes out
 * inside an optional {@code vbparity:quiet_advancements} payload; the client applies it as a normal update packet with
 * toasts off. Clients without the channel get the 1.21.1 fallback (a reset packet, see {@code rdata/QuietGrant}).
 */
public final class QuietAdvancements {
    /** Server: set while a quiet flush runs, so its update packet is sent as the payload. */
    public static final ThreadLocal<Boolean> SENDING = ThreadLocal.withInitial(() -> false);
    /** Client: set while a quiet update is applied ({@code ClientAdvancementsQuietMixin} skips the toasts). */
    public static volatile boolean applyingQuietly;

    private QuietAdvancements() {
    }

    public record Payload(ClientboundUpdateAdvancementsPacket packet) implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<Payload> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(VBParity.MOD_ID, "quiet_advancements"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Payload> STREAM_CODEC =
            ClientboundUpdateAdvancementsPacket.STREAM_CODEC.map(Payload::new, Payload::packet);

        @Override
        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Whether the player's client can take a quiet (toast-free, non-reset) update. */
    public static boolean canSendQuietly(ServerPlayer player) {
        return player.connection != null && player.connection.hasChannel(Payload.TYPE);
    }

    /** Native {@code flushDirty(player, false)}: the pending progress as one quiet update. */
    public static void flushQuietly(ServerPlayer player) {
        boolean previous = SENDING.get();
        SENDING.set(true);
        try {
            player.getAdvancements().flushDirty(player);
        } finally {
            SENDING.set(previous);
        }
    }
}
