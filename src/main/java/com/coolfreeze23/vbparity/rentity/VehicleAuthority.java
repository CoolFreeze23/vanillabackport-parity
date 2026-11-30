package com.coolfreeze23.vbparity.rentity;

import com.coolfreeze23.vbparity.VBParity;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import org.jetbrains.annotations.Nullable;

/**
 * RES-ENT-E15: the current game's client-authoritative vehicles. A vehicle steered by a player is simulated by that
 * player's client; native ServerboundMoveVehiclePacket carries the client's on-ground flag, and the server takes on-ground
 * and fall damage from it (setOnGroundWithMovement + doCheckFallDamage with the client's delta) while its own replay of
 * the move updates on-ground only when it moved vertically, deals no fall damage and runs no restitution.
 *
 * <p>The 1.21.1 packet has no on-ground field, so a client with this mod sends it first in an optional
 * {@code vbparity:vehicle_on_ground} payload, right before each vehicle move packet. The server uses the native rules
 * for a move packet that has such a flag; vanilla clients (no payload) keep the 1.21.1 server simulation, so they still
 * connect and still take fall damage.
 */
@EventBusSubscriber(modid = VBParity.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public final class VehicleAuthority {
    private static final ThreadLocal<Boolean> CLIENT_MOVE = ThreadLocal.withInitial(() -> Boolean.FALSE);

    /** Kept on ServerGamePacketListenerImpl (ServerVehicleAuthorityMixin). */
    public interface State {
        void vbp$setPendingVehicleOnGround(@Nullable Boolean onGround);

        @Nullable
        Boolean vbp$pendingVehicleOnGround();
    }

    public record VehicleOnGroundPayload(boolean onGround) implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<VehicleOnGroundPayload> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(VBParity.MOD_ID, "vehicle_on_ground"));
        public static final StreamCodec<ByteBuf, VehicleOnGroundPayload> CODEC =
            ByteBufCodecs.BOOL.map(VehicleOnGroundPayload::new, VehicleOnGroundPayload::onGround);

        @Override
        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    private VehicleAuthority() {
    }

    public static boolean on() {
        return REntity.on(ParityConfig.NATIVE_VEHICLE_CLIENT_AUTHORITY);
    }

    @SubscribeEvent
    public static void onRegisterPayloads(RegisterPayloadHandlersEvent event) {
        event.registrar("1").optional().playToServer(VehicleOnGroundPayload.TYPE, VehicleOnGroundPayload.CODEC, (payload, context) -> {
            if (context.player() instanceof ServerPlayer player && player.connection instanceof State state) {
                state.vbp$setPendingVehicleOnGround(payload.onGround());
            }
        });
    }

    /** True inside the server's replay of a client-authoritative vehicle move (handleMoveVehicle's move call). */
    public static boolean clientMove() {
        return CLIENT_MOVE.get();
    }

    public static void runClientMove(Runnable move) {
        boolean previous = CLIENT_MOVE.get();
        CLIENT_MOVE.set(Boolean.TRUE);
        try {
            move.run();
        } finally {
            CLIENT_MOVE.set(previous);
        }
    }
}
