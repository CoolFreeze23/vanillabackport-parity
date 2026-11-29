package com.coolfreeze23.vbparity.player.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * VP-UI11: the current game's bobber hits through hitTargetOrDeflectSelf (it bounces off breezes, #deflects_projectiles)
 * and lets go of a hooked entity that died or turned spectator (canInteractWithLevel).
 */
@Mixin(FishingHook.class)
public abstract class FishingHookMixin extends Projectile {
    protected FishingHookMixin(EntityType<? extends Projectile> type, Level level) {
        super(type, level);
    }

    @WrapOperation(method = "checkCollision", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/projectile/FishingHook;onHit(Lnet/minecraft/world/phys/HitResult;)V"))
    private void vbp$deflectable(FishingHook self, HitResult hit, Operation<Void> original) {
        if (ParityConfig.NATIVE_FISHING_HOOK_TARGETS.get()) {
            this.hitTargetOrDeflectSelf(hit);
        } else {
            original.call(self, hit);
        }
    }

    @WrapOperation(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;isRemoved()Z"))
    private boolean vbp$letGoOfDead(Entity hooked, Operation<Boolean> original) {
        boolean removed = original.call(hooked);
        return removed || ParityConfig.NATIVE_FISHING_HOOK_TARGETS.get() && (!hooked.isAlive() || hooked.isSpectator());
    }
}
