package com.coolfreeze23.vbparity.player.mixin;

import com.coolfreeze23.vbparity.player.NativeXp;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.entity.projectile.ThrownExperienceBottle;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * VP-HX07: a bottle o' enchanting's orbs come out at the exact hit point, pushed off the face that was hit (or back
 * along the flight path for an entity hit) and moving away from it. The amount is the same.
 */
@Mixin(ThrownExperienceBottle.class)
public abstract class ThrownExperienceBottleMixin extends ThrowableItemProjectile {
    protected ThrownExperienceBottleMixin(EntityType<? extends ThrowableItemProjectile> type, Level level) {
        super(type, level);
    }

    @WrapOperation(method = "onHit", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/ExperienceOrb;award(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/phys/Vec3;I)V"))
    private void vbp$awardWithDirection(ServerLevel level, Vec3 pos, int amount, Operation<Void> original, @Local(argsOnly = true) HitResult hit) {
        if (!ParityConfig.NATIVE_XP_ORB_PHYSICS.get()) {
            original.call(level, pos, amount);
            return;
        }
        Vec3 rough = hit instanceof BlockHitResult block
            ? Vec3.atLowerCornerOf(block.getDirection().getNormal())
            : this.getDeltaMovement().scale(-1.0);
        NativeXp.awardWithDirection(level, hit.getLocation(), rough, amount);
    }
}
