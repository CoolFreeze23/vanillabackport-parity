package com.coolfreeze23.vbparity.fnet;

import com.coolfreeze23.vbparity.VBParity;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.protocol.game.ClientboundBundlePacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * FIN-SERVER-35: the current game sends entity velocity as an {@code LpVec3} (up to about 1.7e10 per axis); 1.21.1
 * clamps each axis to ±3.9 blocks per tick in {@code ClientboundSetEntityMotionPacket} and {@code ClientboundAddEntityPacket}.
 * Both packets keep the unclamped vector they were built from ({@link Holder}). When the server sends one whose vector
 * goes past the clamp to a client with this mod, {@code vbparity:entity_motion} follows it with the full vector, and the
 * client applies it right after the vanilla packet. Clients without the channel keep the clamped speed.
 */
public final class EntityMotionSync {
    public static final double CLAMP = 3.9;

    private EntityMotionSync() {
    }

    /** Implemented by both packets: the velocity before the 1.21.1 clamp, or null for a decoded packet. */
    public interface Holder {
        @Nullable
        Vec3 vbp$fullMotion();

        void vbp$setFullMotion(@Nullable Vec3 motion);
    }

    /** {@code added}: the velocity came with the add-entity packet (applied there only to living entities, as 1.21.1 reads it). */
    public record Payload(int entityId, Vec3 motion, boolean added) implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<Payload> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(VBParity.MOD_ID, "entity_motion"));
        public static final StreamCodec<ByteBuf, Payload> STREAM_CODEC = StreamCodec.of(Payload::write, Payload::read);

        private static void write(ByteBuf out, Payload payload) {
            FriendlyByteBuf buf = new FriendlyByteBuf(out);
            buf.writeVarInt(payload.entityId);
            buf.writeDouble(payload.motion.x);
            buf.writeDouble(payload.motion.y);
            buf.writeDouble(payload.motion.z);
            buf.writeBoolean(payload.added);
        }

        private static Payload read(ByteBuf in) {
            FriendlyByteBuf buf = new FriendlyByteBuf(in);
            return new Payload(buf.readVarInt(), new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble()), buf.readBoolean());
        }

        @Override
        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public static boolean on() {
        return ParityConfig.on(ParityConfig.NATIVE_FULL_VELOCITY_SYNC);
    }

    public static boolean beyondClamp(Vec3 motion) {
        return Math.abs(motion.x) > CLAMP || Math.abs(motion.y) > CLAMP || Math.abs(motion.z) > CLAMP;
    }

    /** The follow-up payload for a packet the server is sending, or null when none is needed. */
    @Nullable
    public static Payload followUp(Packet<?> packet) {
        if (packet instanceof ClientboundSetEntityMotionPacket motion && (Object) motion instanceof Holder holder) {
            Vec3 full = holder.vbp$fullMotion();
            return full != null && beyondClamp(full) ? new Payload(motion.getId(), full, false) : null;
        }
        if (packet instanceof ClientboundAddEntityPacket add && (Object) add instanceof Holder holder) {
            Vec3 full = holder.vbp$fullMotion();
            return full != null && beyondClamp(full) ? new Payload(add.getId(), full, true) : null;
        }
        return null;
    }

    /** The follow-up payloads for a packet going out (a bundle may carry several); empty while the switch is off. */
    public static List<Payload> followUps(Packet<?> packet) {
        if (!on()) {
            return List.of();
        }
        if (packet instanceof ClientboundBundlePacket bundle) {
            List<Payload> payloads = new ArrayList<>();
            for (Packet<?> sub : bundle.subPackets()) {
                Payload payload = followUp(sub);
                if (payload != null) {
                    payloads.add(payload);
                }
            }
            return payloads;
        }
        Payload payload = followUp(packet);
        return payload != null ? List.of(payload) : List.of();
    }

    /** Called after a packet went out on a game connection. */
    public static void afterSend(ServerGamePacketListenerImpl listener, Packet<?> packet) {
        if (!on() || !(packet instanceof ClientboundSetEntityMotionPacket || packet instanceof ClientboundAddEntityPacket
            || packet instanceof ClientboundBundlePacket)) {
            return;
        }
        if (!listener.hasChannel(Payload.TYPE)) {
            return;
        }
        for (Payload payload : followUps(packet)) {
            listener.send(payload);
        }
    }

    /** Client side: the full velocity, as native {@code lerpMotion} / {@code recreateFromPacket} would set it. */
    public static void apply(@Nullable Entity entity, Payload payload) {
        if (entity == null || payload.added() && !(entity instanceof LivingEntity)) {
            return;
        }
        entity.lerpMotion(payload.motion().x, payload.motion().y, payload.motion().z);
    }
}
