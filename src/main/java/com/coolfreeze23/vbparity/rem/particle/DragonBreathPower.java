package com.coolfreeze23.vbparity.rem.particle;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.MapLike;
import com.mojang.serialization.RecordBuilder;
import java.util.stream.Stream;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;

/**
 * FIN-SERVER-16. Native 26.2's {@code dragon_breath} is a {@code PowerParticleOption}: an optional {@code power}
 * (default 1) that {@code DragonBreathParticle.Provider} applies with {@code Particle.setPower}. 1.21.1 registers it as
 * a {@link SimpleParticleType}, and its network format has no power, which a client without this add-on must keep.
 * <p>
 * So the registered type stays, and a dragon breath with an explicit power is this unregistered options object: its
 * {@link #getType()} is the registered {@code minecraft:dragon_breath}, so it saves and syncs under that id. The
 * registered type's codec reads and writes {@code power} ({@link #CODEC}); the network keeps the 1.21.1 format, and
 * {@link DragonBreathPowers} carries the power to clients with this add-on.
 */
public final class DragonBreathPower extends SimpleParticleType {
    private final float power;

    public DragonBreathPower(float power) {
        super(false);
        this.power = power;
    }

    public float power() {
        return this.power;
    }

    @Override
    public SimpleParticleType getType() {
        return ParticleTypes.DRAGON_BREATH;
    }

    @Override
    public boolean getOverrideLimiter() {
        return ParticleTypes.DRAGON_BREATH.getOverrideLimiter();
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof DragonBreathPower that && Float.compare(this.power, that.power) == 0;
    }

    @Override
    public int hashCode() {
        return Float.hashCode(this.power);
    }

    @Override
    public String toString() {
        return "dragon_breath{power:" + this.power + "}";
    }

    public static boolean on() {
        return ParityConfig.on(ParityConfig.NATIVE_DRAGON_BREATH_POWER);
    }

    /** The power a dragon breath option carries (native default 1), or NaN for any other particle. */
    public static float powerOf(Object options) {
        if (options instanceof DragonBreathPower p) {
            return p.power;
        }
        return options == ParticleTypes.DRAGON_BREATH ? 1.0F : Float.NaN;
    }

    /**
     * Native {@code PowerParticleOption.codec}: {@code power} is optional; without it the option is the plain registered
     * type (native: the default instance, which is not written back), with it the power option. Switch off: the 1.21.1
     * unit codec, which ignores the field.
     */
    public static final MapCodec<SimpleParticleType> CODEC = new MapCodec<>() {
        @Override
        public <T> Stream<T> keys(DynamicOps<T> ops) {
            return Stream.of(ops.createString("power"));
        }

        @Override
        public <T> DataResult<SimpleParticleType> decode(DynamicOps<T> ops, MapLike<T> input) {
            T power = on() ? input.get("power") : null;
            if (power == null) {
                return DataResult.success(ParticleTypes.DRAGON_BREATH);
            }
            return Codec.FLOAT.parse(ops, power).map(p -> (SimpleParticleType) new DragonBreathPower(p));
        }

        @Override
        public <T> RecordBuilder<T> encode(SimpleParticleType input, DynamicOps<T> ops, RecordBuilder<T> prefix) {
            if (input instanceof DragonBreathPower p && on()) {
                return prefix.add("power", ops.createFloat(p.power));
            }
            return prefix;
        }
    };

    /**
     * The registered type's network codec: the 1.21.1 format (nothing after the type id), which writes a dragon breath
     * with a power the same as the plain one (the 1.21.1 unit codec refuses any value but the registered type) and
     * always reads the plain one. The power reaches clients with this add-on through {@link DragonBreathPowers}.
     */
    public static final StreamCodec<RegistryFriendlyByteBuf, SimpleParticleType> STREAM_CODEC = StreamCodec.of(
        (buf, value) -> {
        },
        buf -> ParticleTypes.DRAGON_BREATH);
}
