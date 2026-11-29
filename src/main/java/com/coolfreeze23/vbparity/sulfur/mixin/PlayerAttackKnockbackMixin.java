package com.coolfreeze23.vbparity.sulfur.mixin;

import com.coolfreeze23.vbparity.garden.GardenKnockback;
import com.coolfreeze23.vbparity.rng.NativeMth;
import com.blackgear.vanillabackport.common.level.entities.mob.monster.sulfur_cube.SulfurCube;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.sulfur.KnockbackEffect;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalBooleanRef;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * AI-SLF-01, player melee. Native Player.attack: the attack's extra knockback is causeExtraKnockback(..., true); a sweep
 * target is hurt first and then pushed with knockback(0.4, ..., source, damage) (not from an effect). 1.21.1 pushes
 * sweep targets before hurting them, so a block-holding sulfur cube had no pending source yet (plain vanilla push).
 *
 * <p>VP-DM02 (native_sweep_attack): the same native order for every sweep target, and a target whose hurt fails is
 * neither pushed nor given the post-attack enchantment effects (Fire Aspect, victim Thorns). With the switch off the
 * order is changed for sulfur cubes only, as before.
 */
@Mixin(Player.class)
public abstract class PlayerAttackKnockbackMixin {
    @Unique
    private static boolean vbp$nativeOrder(LivingEntity target) {
        return target instanceof SulfurCube || ParityConfig.NATIVE_SWEEP_ATTACK.get();
    }

    @WrapOperation(method = "attack", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;knockback(DDD)V", ordinal = 0))
    private void vbp$attackKnockbackIsExtra(LivingEntity target, double power, double x, double z, Operation<Void> original) {
        KnockbackEffect.run(true, () -> original.call(target, power, x, z));
    }

    @WrapOperation(method = "attack", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;knockback(DDD)V", ordinal = 1))
    private void vbp$sweepPushAfterHurt(LivingEntity target, double power, double x, double z, Operation<Void> original) {
        if (!vbp$nativeOrder(target) || target.level().isClientSide()) {
            original.call(target, power, x, z);
        }
    }

    @WrapOperation(method = "attack", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;hurt(Lnet/minecraft/world/damagesource/DamageSource;F)Z", ordinal = 0))
    private boolean vbp$sweepHurtThenPush(LivingEntity target, DamageSource source, float damage, Operation<Boolean> original,
                                          @Share("vbpSweepHurt") LocalBooleanRef sweepHurt) {
        boolean hurt = original.call(target, source, damage);
        sweepHurt.set(hurt);
        if (hurt && vbp$nativeOrder(target) && !target.level().isClientSide()) {
            Player self = (Player) (Object) this;
            float yaw = self.getYRot() * (float) (Math.PI / 180.0);
            GardenKnockback.enter();
            try {
                KnockbackEffect.run(false, () -> target.knockback(0.4F, NativeMth.sin(yaw), -NativeMth.cos(yaw)));
            } finally {
                GardenKnockback.exit();
            }
        }
        return hurt;
    }

    @WrapWithCondition(method = "attack", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/enchantment/EnchantmentHelper;doPostAttackEffects(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/damagesource/DamageSource;)V", ordinal = 0))
    private boolean vbp$sweepEffectsOnHit(ServerLevel level, Entity victim, DamageSource source, @Share("vbpSweepHurt") LocalBooleanRef sweepHurt) {
        return !ParityConfig.NATIVE_SWEEP_ATTACK.get() || sweepHurt.get();
    }
}
