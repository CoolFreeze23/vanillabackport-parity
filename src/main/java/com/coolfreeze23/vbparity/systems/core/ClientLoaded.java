package com.coolfreeze23.vbparity.systems.core;

import com.coolfreeze23.vbparity.VBParity;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/**
 * SYS-13 (a): the current game's "client loaded" handshake. The server treats a player as not loaded for up to 60 ticks
 * after joining or respawning (native {@code CLIENT_LOADED_TIMEOUT_TIME}), and from death until the respawn, unless the
 * client says earlier that its level is ready (native {@code ServerboundPlayerLoadedPacket}, here an optional
 * {@code vbparity:player_loaded} payload; clients without this mod simply time out). While not loaded the player cannot
 * be hurt and the movement, use, action, interaction and command packets native ignores are ignored.
 */
@EventBusSubscriber(modid = VBParity.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public final class ClientLoaded {
    public static final int TIMEOUT = 60;

    /** The state natively kept on {@code ServerGamePacketListenerImpl}. */
    public interface State {
        boolean vbp$hasClientLoaded();

        void vbp$tickClientLoadTimeout();

        void vbp$markClientLoaded();

        void vbp$markClientUnloadedAfterDeath();

        void vbp$restartClientLoadTimerAfterRespawn();
    }

    public record PlayerLoadedPayload() implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<PlayerLoadedPayload> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(VBParity.MOD_ID, "player_loaded"));
        public static final PlayerLoadedPayload INSTANCE = new PlayerLoadedPayload();
        public static final StreamCodec<ByteBuf, PlayerLoadedPayload> CODEC = StreamCodec.unit(INSTANCE);

        @Override
        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    private ClientLoaded() {
    }

    @SubscribeEvent
    public static void onRegisterPayloads(RegisterPayloadHandlersEvent event) {
        event.registrar("1").optional().playToServer(PlayerLoadedPayload.TYPE, PlayerLoadedPayload.CODEC, (payload, context) -> {
            if (context.player() instanceof ServerPlayer player && player.connection instanceof State state) {
                state.vbp$markClientLoaded();
            }
        });
    }

    /** Native {@code connection.hasClientLoaded()}; true when the switch is off. */
    public static boolean hasClientLoaded(ServerGamePacketListenerImpl connection) {
        return !com.coolfreeze23.vbparity.systems.core.Sw.on(ParityConfig.NATIVE_SPAWN_INVULNERABILITY) || !(connection instanceof State state) || state.vbp$hasClientLoaded();
    }

    public static boolean hasClientLoaded(ServerPlayer player) {
        return player.connection == null || hasClientLoaded(player.connection);
    }
}
