package com.coolfreeze23.vbparity.sweep.env;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;

/** Native 26.2 {@code AmbientParticle} (element of {@code minecraft:visual/ambient_particles}). */
public record AmbientParticle(ParticleOptions particle, float probability) {
    public static final Codec<AmbientParticle> CODEC = RecordCodecBuilder.create(i -> i.group(
            ParticleTypes.CODEC.fieldOf("particle").forGetter(AmbientParticle::particle),
            Codec.floatRange(0.0F, 1.0F).fieldOf("probability").forGetter(AmbientParticle::probability)
    ).apply(i, AmbientParticle::new));

    public boolean canSpawn(RandomSource random) {
        return random.nextFloat() <= this.probability;
    }

    public static List<AmbientParticle> of(ParticleOptions particle, float probability) {
        return List.of(new AmbientParticle(particle, probability));
    }
}
