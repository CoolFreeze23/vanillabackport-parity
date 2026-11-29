package com.coolfreeze23.vbparity.undead.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.undead.UndeadParity;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MaceItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Native Mob.doHurtTarget with a mace.
 * <ul>
 * <li>HOS-M03 (the mace_smash source) is vworld's MobMaceSmashMixin / NativeDamage.attackSource, the one hook for it.</li>
 * <li>HOS-M01: {@code dmg += weaponItem.getItem().getAttackDamageBonus(target, dmg, source)} after the enchantment
 * modifiers (the mace's fall bonus and Density); 1.21.1 never adds it for mobs.</li>
 * <li>HOS-M02: on a hit, {@code weaponItem.hurtEnemy(target, this)} before the post-attack enchantment effects; for a
 * mace that is the smash (speed stop, impulse grace, sound, dust, area knockback). 1.21.1 MaceItem.hurtEnemy only
 * smashes for server players, so the mob smash is the native body (UndeadParity.mobSmash).</li>
 * </ul>
 */
@Mixin(Mob.class)
public abstract class MobMaceAttackMixin {
    @WrapOperation(method = "doHurtTarget", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/Entity;hurt(Lnet/minecraft/world/damagesource/DamageSource;F)Z"))
    private boolean vbp$attackDamageBonus(Entity target, DamageSource source, float damage, Operation<Boolean> original) {
        if (UndeadParity.on(ParityConfig.NATIVE_MOB_MACE_SMASH)) {
            damage += ((Mob) (Object) this).getWeaponItem().getItem().getAttackDamageBonus(target, damage, source);
        }
        return original.call(target, source, damage);
    }

    @Inject(method = "doHurtTarget", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/item/enchantment/EnchantmentHelper;doPostAttackEffects(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/damagesource/DamageSource;)V"))
    private void vbp$smash(Entity target, CallbackInfoReturnable<Boolean> cir) {
        Mob self = (Mob) (Object) this;
        ItemStack weapon = self.getWeaponItem();
        if (target instanceof LivingEntity living && weapon.getItem() instanceof MaceItem && UndeadParity.on(ParityConfig.NATIVE_MOB_MACE_SMASH)) {
            UndeadParity.mobSmash(self, living);
        }
    }
}
