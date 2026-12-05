package com.coolfreeze23.vbparity.rem.mixin;

import com.coolfreeze23.vbparity.rem.particle.DragonBreathPower;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * FIN-SERVER-16: the registered dragon_breath type reads and writes the native power field; its network format
 * stays 1.21.1 for any dragon breath, with or without a power.
 */
@Mixin(SimpleParticleType.class)
public abstract class SimpleParticleTypeCodecMixin {
    @ModifyReturnValue(method = "codec", at = @At("RETURN"))
    private MapCodec<SimpleParticleType> vbp$dragonBreathPower(MapCodec<SimpleParticleType> codec) {
        return (Object) this == ParticleTypes.DRAGON_BREATH ? DragonBreathPower.CODEC : codec;
    }

    @ModifyReturnValue(method = "streamCodec", at = @At("RETURN"))
    private StreamCodec<RegistryFriendlyByteBuf, SimpleParticleType> vbp$dragonBreathStream(StreamCodec<RegistryFriendlyByteBuf, SimpleParticleType> codec) {
        return (Object) this == ParticleTypes.DRAGON_BREATH ? DragonBreathPower.STREAM_CODEC : codec;
    }
}
