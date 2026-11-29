package com.coolfreeze23.vbparity.systems.core.mixin;

import com.coolfreeze23.vbparity.systems.core.PearlDamage;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.ThrownEnderpearl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** SYS-13 (b): marks the pearl landing hurt (native ender_pearl damage). */
@Mixin(ThrownEnderpearl.class)
public abstract class ThrownEnderpearlDamageMixin {
    @WrapOperation(method = "onHit", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;hurt(Lnet/minecraft/world/damagesource/DamageSource;F)Z"))
    private boolean vbp$pearlDamage(Entity owner, DamageSource source, float amount, Operation<Boolean> original) {
        boolean[] result = new boolean[1];
        PearlDamage.run(() -> result[0] = original.call(owner, source, amount));
        return result[0];
    }
}
