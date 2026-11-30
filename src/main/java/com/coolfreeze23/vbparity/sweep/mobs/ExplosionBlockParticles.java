package com.coolfreeze23.vbparity.sweep.mobs;

import com.coolfreeze23.vbparity.VBParity;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.google.common.collect.MapMaker;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.MapLike;
import com.mojang.serialization.RecordBuilder;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.enchantment.effects.ExplodeEffect;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import org.jetbrains.annotations.Nullable;

/**
 * VP-EN10: the current game's explosion block particles ({@code ExplosionParticleInfo}, a weighted list sent in the
 * explode packet and spawned by the client's {@code ClientExplosionTracker}).
 * <ul>
 *   <li>Ordinary explosions (the {@code Level.explode} overloads without particle arguments) use the native default list,
 *   poof (scaling 0.5) and smoke (1.0), weight 1 each.</li>
 *   <li>An enchantment {@code minecraft:explode} effect uses its {@code block_particles} field (read and written by the
 *   effect's codec, kept beside the 1.21.1 record).</li>
 *   <li>Any other caller of the full overload (wind charges, wind-charged) has none, as native passes an empty list.</li>
 * </ul>
 * 1.21.1's explode packet has no such field, so the list and the native block count (every calculated position, also
 * when the explosion keeps its blocks) go in an optional {@code vbparity:explosion_block_particles} payload right after
 * the vanilla packet, to the same players. Clients without this mod join and play as before.
 */
public final class ExplosionBlockParticles {
    private ExplosionBlockParticles() {
    }

    /** Native {@code Weighted<ExplosionParticleInfo>}. */
    public record Info(ParticleOptions particle, float scaling, float speed, int weight) {
        public static final Codec<Info> CODEC = RecordCodecBuilder.create(i -> i.group(
            ParticleTypes.CODEC.fieldOf("particle").forGetter(Info::particle),
            Codec.FLOAT.optionalFieldOf("scaling", 1.0F).forGetter(Info::scaling),
            Codec.FLOAT.optionalFieldOf("speed", 1.0F).forGetter(Info::speed),
            ExtraCodecs.NON_NEGATIVE_INT.fieldOf("weight").forGetter(Info::weight)
        ).apply(i, Info::new));
        public static final StreamCodec<RegistryFriendlyByteBuf, Info> STREAM_CODEC = StreamCodec.composite(
            ParticleTypes.STREAM_CODEC, Info::particle,
            ByteBufCodecs.FLOAT, Info::scaling,
            ByteBufCodecs.FLOAT, Info::speed,
            ByteBufCodecs.VAR_INT, Info::weight,
            Info::new);
    }

    public static final Codec<List<Info>> LIST_CODEC = Info.CODEC.listOf();
    public static final List<Info> DEFAULT = List.of(new Info(ParticleTypes.POOF, 0.5F, 1.0F, 1), new Info(ParticleTypes.SMOKE, 1.0F, 1.0F, 1));

    /** block_particles of decoded ExplodeEffect instances (identity keys). */
    private static final Map<ExplodeEffect, List<Info>> EFFECT_PARTICLES = new MapMaker().weakKeys().makeMap();

    /** The list for the explosion being run on this thread; null means a direct full-overload call (none). */
    public static final ThreadLocal<List<Info>> CURRENT = new ThreadLocal<>();
    /** Set by the server explode hook for the packet loop. */
    public static final ThreadLocal<Payload> PENDING = new ThreadLocal<>();

    /** Test hook: the last server explosion's block count and list. */
    public static volatile int lastBlockCount = -1;
    @Nullable public static volatile List<Info> lastParticles;

    public static boolean on() {
        return ParityConfig.on(ParityConfig.NATIVE_EXPLOSION_BLOCK_PARTICLES);
    }

    public static List<Info> of(ExplodeEffect effect) {
        return EFFECT_PARTICLES.getOrDefault(effect, List.of());
    }

    public static int totalWeight(List<Info> list) {
        int total = 0;
        for (Info info : list) {
            total += info.weight();
        }
        return total;
    }

    /** Native {@code WeightedList.getRandomOrThrow}: one nextInt(total), then the cumulative walk. */
    public static Info pick(List<Info> list, RandomSource random) {
        int selection = random.nextInt(totalWeight(list));
        for (Info info : list) {
            selection -= info.weight();
            if (selection < 0) {
                return info;
            }
        }
        return list.get(list.size() - 1);
    }

    /** Wraps the 1.21.1 ExplodeEffect map codec with the native optional {@code block_particles} field. */
    public static MapCodec<ExplodeEffect> withBlockParticles(MapCodec<ExplodeEffect> base) {
        MapCodec<List<Info>> field = LIST_CODEC.optionalFieldOf("block_particles", List.of());
        return new MapCodec<>() {
            @Override
            public <T> Stream<T> keys(DynamicOps<T> ops) {
                return Stream.concat(base.keys(ops), field.keys(ops));
            }

            @Override
            public <T> DataResult<ExplodeEffect> decode(DynamicOps<T> ops, MapLike<T> input) {
                return base.decode(ops, input).flatMap(effect -> field.decode(ops, input).map(list -> {
                    if (!list.isEmpty()) {
                        EFFECT_PARTICLES.put(effect, List.copyOf(list));
                    }
                    return effect;
                }));
            }

            @Override
            public <T> RecordBuilder<T> encode(ExplodeEffect effect, DynamicOps<T> ops, RecordBuilder<T> prefix) {
                RecordBuilder<T> builder = base.encode(effect, ops, prefix);
                List<Info> list = ExplosionBlockParticles.of(effect);
                return list.isEmpty() ? builder : field.encode(list, ops, builder);
            }
        };
    }

    public static void record(Vec3 center, float radius, int blockCount) {
        List<Info> list = CURRENT.get();
        if (list == null) {
            list = List.of();
        }
        lastBlockCount = blockCount;
        lastParticles = list;
        PENDING.set(on() && totalWeight(list) > 0 ? new Payload(center, radius, blockCount, list) : null);
    }

    public static void sendTo(ServerPlayer player) {
        Payload payload = PENDING.get();
        if (payload != null && player.connection != null && player.connection.hasChannel(Payload.TYPE)) {
            PacketDistributor.sendToPlayer(player, payload);
        }
    }

    public record Payload(Vec3 center, float radius, int blockCount, List<Info> particles) implements CustomPacketPayload {
        private static final StreamCodec<io.netty.buffer.ByteBuf, Vec3> VEC3 = StreamCodec.composite(
            ByteBufCodecs.DOUBLE, Vec3::x, ByteBufCodecs.DOUBLE, Vec3::y, ByteBufCodecs.DOUBLE, Vec3::z, Vec3::new);
        public static final Type<Payload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(VBParity.MOD_ID, "explosion_block_particles"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Payload> STREAM_CODEC = StreamCodec.composite(
            VEC3, Payload::center,
            ByteBufCodecs.FLOAT, Payload::radius,
            ByteBufCodecs.VAR_INT, Payload::blockCount,
            Info.STREAM_CODEC.apply(ByteBufCodecs.list()), Payload::particles,
            Payload::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    @EventBusSubscriber(modid = VBParity.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
    public static final class ModEvents {
        private ModEvents() {
        }

        @SubscribeEvent
        public static void registerPayloads(RegisterPayloadHandlersEvent event) {
            event.registrar("1").optional().playToClient(Payload.TYPE, Payload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> com.coolfreeze23.vbparity.sweep.mobs.client.ClientExplosionTracker.track(payload)));
        }
    }
}
