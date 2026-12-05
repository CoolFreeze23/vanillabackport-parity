package com.coolfreeze23.vbparity.rem.particle;

import com.coolfreeze23.vbparity.VBParity;
import io.netty.buffer.ByteBuf;
import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.AreaEffectCloud;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/**
 * FIN-SERVER-16, network side. The 1.21.1 particle packet and entity data write a dragon breath without its power, which
 * a client without this add-on needs. A client with it gets the power in optional payloads instead:
 * <ul>
 * <li>{@link Particles}: sent in place of a {@code ClientboundLevelParticlesPacket} whose particle has a power
 * ({@code /particle dragon_breath{power:…}}); the client rebuilds the packet and handles it as usual;</li>
 * <li>{@link CloudPower}: an area effect cloud's dragon breath power, when the player starts tracking it and when its
 * particle changes.</li>
 * </ul>
 * The client applies the power in {@code DragonBreathParticle.Provider} like native.
 */
public final class DragonBreathPowers {
    private DragonBreathPowers() {
    }

    /** A particle packet with the dragon breath power. */
    public record Particles(double x, double y, double z, float xDist, float yDist, float zDist, float maxSpeed, int count,
                            boolean overrideLimiter, float power) implements CustomPacketPayload {
        public static final Type<Particles> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(VBParity.MOD_ID, "dragon_breath_particles"));
        public static final StreamCodec<ByteBuf, Particles> STREAM_CODEC = StreamCodec.of(
            (buf, p) -> {
                FriendlyByteBuf out = new FriendlyByteBuf(buf);
                out.writeDouble(p.x);
                out.writeDouble(p.y);
                out.writeDouble(p.z);
                out.writeFloat(p.xDist);
                out.writeFloat(p.yDist);
                out.writeFloat(p.zDist);
                out.writeFloat(p.maxSpeed);
                out.writeInt(p.count);
                out.writeBoolean(p.overrideLimiter);
                out.writeFloat(p.power);
            },
            buf -> {
                FriendlyByteBuf in = new FriendlyByteBuf(buf);
                return new Particles(in.readDouble(), in.readDouble(), in.readDouble(), in.readFloat(), in.readFloat(), in.readFloat(),
                    in.readFloat(), in.readInt(), in.readBoolean(), in.readFloat());
            });

        @Override
        public Type<Particles> type() {
            return TYPE;
        }

        public ClientboundLevelParticlesPacket toPacket() {
            return new ClientboundLevelParticlesPacket(new DragonBreathPower(this.power), this.overrideLimiter, this.x, this.y, this.z,
                this.xDist, this.yDist, this.zDist, this.maxSpeed, this.count);
        }
    }

    /** An area effect cloud's dragon breath power; NaN clears it. */
    public record CloudPower(int entityId, float power) implements CustomPacketPayload {
        public static final Type<CloudPower> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(VBParity.MOD_ID, "cloud_particle_power"));
        public static final StreamCodec<ByteBuf, CloudPower> STREAM_CODEC = StreamCodec.of(
            (buf, p) -> {
                FriendlyByteBuf out = new FriendlyByteBuf(buf);
                out.writeVarInt(p.entityId);
                out.writeFloat(p.power);
            },
            buf -> {
                FriendlyByteBuf in = new FriendlyByteBuf(buf);
                return new CloudPower(in.readVarInt(), in.readFloat());
            });

        @Override
        public Type<CloudPower> type() {
            return TYPE;
        }
    }

    /** Client handlers, set by the client setup so this class has no client references. */
    private static Consumer<Particles> particleHandler = p -> {
    };
    private static Consumer<CloudPower> cloudHandler = p -> {
    };

    public static void setClientHandlers(Consumer<Particles> particles, Consumer<CloudPower> clouds) {
        particleHandler = particles;
        cloudHandler = clouds;
    }

    @EventBusSubscriber(modid = VBParity.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
    public static final class ModEvents {
        private ModEvents() {
        }

        @SubscribeEvent
        static void registerPayloads(RegisterPayloadHandlersEvent event) {
            event.registrar("1").optional()
                .playToClient(Particles.TYPE, Particles.STREAM_CODEC, (payload, context) -> context.enqueueWork(() -> particleHandler.accept(payload)))
                .playToClient(CloudPower.TYPE, CloudPower.STREAM_CODEC, (payload, context) -> context.enqueueWork(() -> cloudHandler.accept(payload)));
        }
    }

    @EventBusSubscriber(modid = VBParity.MOD_ID)
    public static final class GameEvents {
        private GameEvents() {
        }

        @SubscribeEvent
        static void startTracking(PlayerEvent.StartTracking event) {
            if (event.getTarget() instanceof AreaEffectCloud cloud && event.getEntity() instanceof ServerPlayer player) {
                cloudPayload(cloud).ifPresent(payload -> {
                    if (player.connection.hasChannel(CloudPower.TYPE)) {
                        PacketDistributor.sendToPlayer(player, payload);
                    }
                });
            }
        }
    }

    /** The payload that replaces a particle packet for a client with this add-on, if the packet's particle has a power. */
    public static Optional<Particles> payloadFor(Packet<?> packet) {
        if (!DragonBreathPower.on() || !(packet instanceof ClientboundLevelParticlesPacket p) || !(p.getParticle() instanceof DragonBreathPower power)) {
            return Optional.empty();
        }
        return Optional.of(new Particles(p.getX(), p.getY(), p.getZ(), p.getXDist(), p.getYDist(), p.getZDist(), p.getMaxSpeed(), p.getCount(),
            p.isOverrideLimiter(), power.power()));
    }

    /** Sends a particle packet, or its power payload to a client with this add-on. */
    public static void send(ServerPlayer player, Packet<?> packet, Consumer<Packet<?>> vanillaSend) {
        Optional<Particles> payload = payloadFor(packet);
        if (payload.isPresent() && player.connection.hasChannel(Particles.TYPE)) {
            PacketDistributor.sendToPlayer(player, payload.get());
        } else {
            vanillaSend.accept(packet);
        }
    }

    /** The power payload of a cloud whose particle is a dragon breath with a power. */
    public static Optional<CloudPower> cloudPayload(AreaEffectCloud cloud) {
        if (!DragonBreathPower.on()) {
            return Optional.empty();
        }
        ParticleOptions particle = cloud.getParticle();
        return particle instanceof DragonBreathPower p ? Optional.of(new CloudPower(cloud.getId(), p.power())) : Optional.empty();
    }

    /**
     * A cloud's particle is being set on the server: tell the clients with this add-on its new power, or clear it when
     * the old particle had a power and the new one has none. Other changes send nothing.
     */
    public static void cloudParticleSet(AreaEffectCloud cloud, ParticleOptions oldParticle, ParticleOptions newParticle) {
        if (!(cloud.level() instanceof ServerLevel level) || !DragonBreathPower.on()) {
            return;
        }
        CloudPower payload;
        if (newParticle instanceof DragonBreathPower p) {
            payload = new CloudPower(cloud.getId(), p.power());
        } else if (oldParticle instanceof DragonBreathPower) {
            payload = new CloudPower(cloud.getId(), Float.NaN);
        } else {
            return;
        }
        for (ServerPlayer player : level.players()) {
            if (player.connection.hasChannel(CloudPower.TYPE)) {
                PacketDistributor.sendToPlayer(player, payload);
            }
        }
    }
}
