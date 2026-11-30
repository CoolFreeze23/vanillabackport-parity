package com.coolfreeze23.vbparity.engine.mixin;

import com.coolfreeze23.vbparity.engine.BorderClip;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.entity.projectile.ProjectileDeflection;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * ENG-C01: native FishingHook.shouldBounceOnWorldBorder is true: a border hit is reversed (owner kept) and the motion
 * scaled by 0.2 instead of landing the hook on the border (Projectile.hitTargetOrDeflectSelf).
 */
@Mixin(FishingHook.class)
public abstract class FishingHookBorderMixin {
    @WrapOperation(method = "checkCollision", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/projectile/FishingHook;onHit(Lnet/minecraft/world/phys/HitResult;)V"))
    private void vbp$bounceOnBorder(FishingHook hook, HitResult hit, Operation<Void> original) {
        if (BorderClip.isWorldBorderHit(hit) && ParityConfig.on(ParityConfig.NATIVE_PROJECTILE_BORDER_HIT)
                && hook.deflect(ProjectileDeflection.REVERSE, null, hook.getOwner(), false)) {
            hook.setDeltaMovement(hook.getDeltaMovement().scale(0.2));
            return;
        }
        original.call(hook, hit);
    }
}
