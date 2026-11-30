package com.coolfreeze23.vbparity.sweep.mobs.mixin;

import com.coolfreeze23.vbparity.sweep.mobs.ExplosionBlockParticles;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * VP-EN10: native {@code Level.explode} overloads without particle arguments pass {@code DEFAULT_EXPLOSION_BLOCK_PARTICLES}
 * (poof and smoke) to the full overload.
 */
@Mixin(Level.class)
public abstract class LevelDefaultExplosionMixin {
    @WrapOperation(method = {
        "explode(Lnet/minecraft/world/entity/Entity;DDDFLnet/minecraft/world/level/Level$ExplosionInteraction;)Lnet/minecraft/world/level/Explosion;",
        "explode(Lnet/minecraft/world/entity/Entity;DDDFZLnet/minecraft/world/level/Level$ExplosionInteraction;)Lnet/minecraft/world/level/Explosion;",
        "explode(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/damagesource/DamageSource;Lnet/minecraft/world/level/ExplosionDamageCalculator;Lnet/minecraft/world/phys/Vec3;FZLnet/minecraft/world/level/Level$ExplosionInteraction;)Lnet/minecraft/world/level/Explosion;",
        "explode(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/damagesource/DamageSource;Lnet/minecraft/world/level/ExplosionDamageCalculator;DDDFZLnet/minecraft/world/level/Level$ExplosionInteraction;)Lnet/minecraft/world/level/Explosion;"
    }, at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/Level;explode(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/damagesource/DamageSource;Lnet/minecraft/world/level/ExplosionDamageCalculator;DDDFZLnet/minecraft/world/level/Level$ExplosionInteraction;Lnet/minecraft/core/particles/ParticleOptions;Lnet/minecraft/core/particles/ParticleOptions;Lnet/minecraft/core/Holder;)Lnet/minecraft/world/level/Explosion;"))
    private Explosion vbp$defaultBlockParticles(Level level, Entity source, DamageSource damageSource, ExplosionDamageCalculator calculator,
                                                double x, double y, double z, float radius, boolean fire, Level.ExplosionInteraction interaction,
                                                ParticleOptions small, ParticleOptions large, Holder<SoundEvent> sound, Operation<Explosion> original) {
        List<ExplosionBlockParticles.Info> previous = ExplosionBlockParticles.CURRENT.get();
        ExplosionBlockParticles.CURRENT.set(ExplosionBlockParticles.DEFAULT);
        try {
            return original.call(level, source, damageSource, calculator, x, y, z, radius, fire, interaction, small, large, sound);
        } finally {
            ExplosionBlockParticles.CURRENT.set(previous);
        }
    }
}
