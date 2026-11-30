package com.coolfreeze23.vbparity.engine.mixin;

import com.coolfreeze23.vbparity.misc.mixin.ProjectileOwnerAccessor;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalBooleanRef;
import com.llamalad7.mixinextras.sugar.ref.LocalFloatRef;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Native ServerExplosion.hurtEntities / createFire on the 1.21.1 Explosion (the knockback push itself is in
 * garden/mixin/ExplosionMixin, ENG-B02).
 * <ul>
 * <li>ENG-B03: a redirectable projectile (fireball, wind charges) hit by the blast gets the damage source's causing entity
 * as owner, or none.</li>
 * <li>ENG-B04: an entity at the centre (direction length below 1.0E-5F) is still processed, with zero knockback
 * ({@code Vec3.normalize} returns ZERO).</li>
 * <li>ENG-B05: the knockback uses the exposure measured before {@code hurt}.</li>
 * <li>ENG-B06: fire uses {@code level.random}.</li>
 * </ul>
 */
@Mixin(Explosion.class)
public abstract class ExplosionEngineMixin {
    @Shadow
    @Final
    private Level level;
    @Shadow
    @Final
    private DamageSource damageSource;

    @Inject(method = "explode", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;onExplosionHit(Lnet/minecraft/world/entity/Entity;)V"))
    private void vbp$redirectProjectile(CallbackInfo ci, @Local Entity entity) {
        if (entity instanceof Projectile projectile && entity.getType().is(EntityTypeTags.REDIRECTABLE_PROJECTILE)
                && ParityConfig.on(ParityConfig.NATIVE_EXPLOSION_REDIRECTS_PROJECTILES)) {
            Entity owner = this.damageSource.getEntity();
            if (owner != null) {
                projectile.setOwner(owner);
            } else {
                ((ProjectileOwnerAccessor) projectile).vbp$setOwnerUUID(null);
                ((ProjectileCachedOwnerAccessor) projectile).vbp$setCachedOwner(null);
            }
        }
    }

    @WrapOperation(method = "explode", at = @At(value = "INVOKE", target = "Ljava/lang/Math;sqrt(D)D", ordinal = 2))
    private double vbp$centreEntity(double square, Operation<Double> original, @Share("vbp$centre") LocalBooleanRef centre) {
        double length = original.call(square);
        boolean tiny = length < 1.0E-5F && ParityConfig.on(ParityConfig.NATIVE_EXPLOSION_CENTRE_ENTITY);
        centre.set(tiny);
        return tiny ? 1.0 : length;
    }

    @WrapOperation(method = "explode", at = @At(value = "NEW", target = "(DDD)Lnet/minecraft/world/phys/Vec3;", ordinal = 2))
    private Vec3 vbp$centreNoKnockback(double x, double y, double z, Operation<Vec3> original, @Share("vbp$centre") LocalBooleanRef centre) {
        return centre.get() ? Vec3.ZERO : original.call(x, y, z);
    }

    @Inject(method = "explode", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/ExplosionDamageCalculator;shouldDamageEntity(Lnet/minecraft/world/level/Explosion;Lnet/minecraft/world/entity/Entity;)Z"))
    private void vbp$exposureBeforeHurt(CallbackInfo ci, @Local Entity entity, @Share("vbp$exposure") LocalFloatRef exposure,
                                        @Share("vbp$hasExposure") LocalBooleanRef has) {
        boolean on = ParityConfig.on(ParityConfig.NATIVE_EXPLOSION_EXPOSURE_ONCE);
        has.set(on);
        if (on) {
            exposure.set(Explosion.getSeenPercent(((Explosion) (Object) this).center(), entity));
        }
    }

    @WrapOperation(method = "explode", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/Explosion;getSeenPercent(Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/entity/Entity;)F"))
    private float vbp$sameExposure(Vec3 center, Entity entity, Operation<Float> original, @Share("vbp$exposure") LocalFloatRef exposure,
                                   @Share("vbp$hasExposure") LocalBooleanRef has) {
        return has.get() ? exposure.get() : original.call(center, entity);
    }

    @WrapOperation(method = "finalizeExplosion", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/RandomSource;nextInt(I)I"))
    private int vbp$fireLevelRandom(RandomSource random, int bound, Operation<Integer> original) {
        return original.call(ParityConfig.on(ParityConfig.NATIVE_EXPLOSION_FIRE_RANDOM) ? this.level.random : random, bound);
    }
}
