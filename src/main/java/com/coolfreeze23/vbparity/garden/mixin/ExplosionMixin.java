package com.coolfreeze23.vbparity.garden.mixin;

import com.blackgear.vanillabackport.common.level.entities.mob.monster.creaking.Creaking;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.vblocks.mixin.AbstractArrowAccessor;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Native ServerExplosion applies knockback with {@code entity.push(knockback)}; 1.21.1 sets the motion directly.
 * <ul>
 * <li>ENG-B02 (native_explosion_push): every entity is pushed through its own push (wind charges ignore it, block-attached
 * entities break, fixed item frames stay, the entity gets hasImpulse so it is synced at once). Arrows stuck in a block are
 * not moved (native AbstractArrow.push only moves while not in ground). Non-finite knockback is dropped, as natively.</li>
 * <li>AI-CRK-D1: with that switch off, VB's creaking is still pushed through Creaking.push, which a frozen creaking ignores.</li>
 * </ul>
 */
@Mixin(Explosion.class)
public abstract class ExplosionMixin {
    @WrapOperation(method = "explode", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;setDeltaMovement(Lnet/minecraft/world/phys/Vec3;)V"))
    private void vbparity$garden$creakingPush(Entity entity, Vec3 motion, Operation<Void> original, @Local(ordinal = 1) Vec3 knockback) {
        if (ParityConfig.on(ParityConfig.NATIVE_EXPLOSION_PUSH)) {
            // the knockback local (after NeoForge's ExplosionKnockbackEvent), exactly what native pushes
            Vec3 impulse = knockback;
            if (!Double.isFinite(impulse.x) || !Double.isFinite(impulse.y) || !Double.isFinite(impulse.z)) {
                return;
            }
            if (entity instanceof AbstractArrow arrow && ((AbstractArrowAccessor) arrow).vbp$inGround()) {
                return;
            }
            entity.push(impulse.x, impulse.y, impulse.z);
        } else if (entity instanceof Creaking creaking) {
            Vec3 impulse = motion.subtract(creaking.getDeltaMovement());
            creaking.push(impulse.x, impulse.y, impulse.z);
        } else {
            original.call(entity, motion);
        }
    }
}
