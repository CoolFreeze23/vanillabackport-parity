package com.coolfreeze23.vbparity.player.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.projectile.SpectralArrow;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * VP-TW18 (native_spectral_trail, client-visible): the trail is the white "effect" particle (native
 * {@code SpellParticleOption.create(EFFECT, -1, 1.0F)}); 1.21.1's EFFECT takes no colour, so the plain one is used.
 */
@Mixin(SpectralArrow.class)
public abstract class SpectralArrowTrailMixin {
    @ModifyArg(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;addParticle(Lnet/minecraft/core/particles/ParticleOptions;DDDDDD)V"), index = 0)
    private ParticleOptions vbp$effectParticle(ParticleOptions particle) {
        return particle == ParticleTypes.INSTANT_EFFECT && ParityConfig.NATIVE_SPECTRAL_TRAIL.get() ? ParticleTypes.EFFECT : particle;
    }
}
