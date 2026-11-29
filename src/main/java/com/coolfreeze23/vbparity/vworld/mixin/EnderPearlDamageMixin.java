package com.coolfreeze23.vbparity.vworld.mixin;

import com.coolfreeze23.vbparity.vworld.NativeDamage;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.projectile.ThrownEnderpearl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** WORLD-16: the ender pearl landing damage is the native ender_pearl type (in #is_fall, so Feather Falling still applies). */
@Mixin(ThrownEnderpearl.class)
public abstract class EnderPearlDamageMixin {
    @ModifyExpressionValue(method = "onHit", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/damagesource/DamageSources;fall()Lnet/minecraft/world/damagesource/DamageSource;"))
    private DamageSource vbp$enderPearl(DamageSource original) {
        return NativeDamage.pearlSource((ThrownEnderpearl) (Object) this, original);
    }
}
