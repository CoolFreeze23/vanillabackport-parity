package com.coolfreeze23.vbparity.hostile.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.AbstractHurtingProjectile;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.entity.projectile.windcharge.AbstractWindCharge;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * HOS-B01: the current game's {@code AbstractHurtingProjectile.tick} order: inertia first (v' = (v + n*accel) * 0.95,
 * 0.8 in water), then the hit test along the new velocity, the move to the exact hit point (or the full step), block
 * effects, {@code Projectile.tick}, burning, and only then the hit (if still alive). 1.21.1 hits from the start of the
 * tick and moves with last tick's velocity. Applies to fireballs, wither skulls and dragon fireballs (and other mods'
 * subclasses that call super); wind charges keep 1.21.1 order here. NeoForge's projectile impact event still fires.
 */
@Mixin(AbstractHurtingProjectile.class)
public abstract class HurtingProjectileTickMixin extends Projectile {
    @Shadow
    public double accelerationPower;

    protected HurtingProjectileTickMixin(EntityType<? extends Projectile> type, Level level) {
        super(type, level);
    }

    @Shadow
    protected abstract ClipContext.Block getClipType();

    @Shadow
    protected abstract boolean shouldBurn();

    @Shadow
    @Nullable
    protected abstract ParticleOptions getTrailParticle();

    @Shadow
    protected abstract float getInertia();

    @Shadow
    protected abstract float getLiquidInertia();

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void vbp$nativeTick(CallbackInfo ci) {
        if ((Object) this instanceof AbstractWindCharge || !ParityConfig.NATIVE_HURTING_PROJECTILE_TICK.get()) {
            return;
        }
        ci.cancel();
        Entity owner = this.getOwner();
        this.vbp$applyInertia();
        if (this.level().isClientSide || (owner == null || !owner.isRemoved()) && this.level().hasChunkAt(this.blockPosition())) {
            HitResult hitResult = ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity, this.getClipType());
            Vec3 newPosition;
            if (hitResult.getType() != HitResult.Type.MISS) {
                newPosition = hitResult.getLocation();
            } else {
                newPosition = this.position().add(this.getDeltaMovement());
            }
            ProjectileUtil.rotateTowardsMovement(this, 0.2F);
            this.setPos(newPosition);
            this.checkInsideBlocks();
            super.tick();
            if (this.shouldBurn()) {
                this.igniteForSeconds(1.0F);
            }
            if (hitResult.getType() != HitResult.Type.MISS && this.isAlive()
                && !net.neoforged.neoforge.event.EventHooks.onProjectileImpact(this, hitResult)) {
                this.hitTargetOrDeflectSelf(hitResult);
            }
            ParticleOptions trail = this.getTrailParticle();
            Vec3 position = this.position();
            if (trail != null) {
                this.level().addParticle(trail, position.x, position.y + 0.5, position.z, 0.0, 0.0, 0.0);
            }
        } else {
            this.discard();
        }
    }

    @Unique
    private void vbp$applyInertia() {
        Vec3 movement = this.getDeltaMovement();
        Vec3 position = this.position();
        float inertia;
        if (this.isInWater()) {
            for (int i = 0; i < 4; i++) {
                this.level().addParticle(ParticleTypes.BUBBLE, position.x - movement.x * 0.25, position.y - movement.y * 0.25,
                    position.z - movement.z * 0.25, movement.x, movement.y, movement.z);
            }
            inertia = this.getLiquidInertia();
        } else {
            inertia = this.getInertia();
        }
        this.setDeltaMovement(movement.add(movement.normalize().scale(this.accelerationPower)).scale(inertia));
    }
}
