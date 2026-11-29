package com.coolfreeze23.vbparity.vworld.mixin;

import com.coolfreeze23.vbparity.vworld.NativeDamage;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** WORLD-16: a falling mob hitting with a mace deals mace_smash damage (native Mob.doHurtTarget, weapon.getDamageSource). */
@Mixin(Mob.class)
public abstract class MobMaceSmashMixin {
    @ModifyExpressionValue(method = "doHurtTarget", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/damagesource/DamageSources;mobAttack(Lnet/minecraft/world/entity/LivingEntity;)Lnet/minecraft/world/damagesource/DamageSource;"))
    private DamageSource vbp$maceSmash(DamageSource original) {
        Mob self = (Mob) (Object) this;
        return NativeDamage.attackSource(self, self.getWeaponItem(), original);
    }
}
