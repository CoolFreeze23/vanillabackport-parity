package com.coolfreeze23.vbparity.systems.component.mixin;

import com.coolfreeze23.vbparity.systems.component.NativeComponents;
import com.coolfreeze23.vbparity.systems.component.type.SimpleComponents.Weapon;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.DiggerItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MaceItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.TridentItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * The 1.21.1 weapons that damage themselves per hit (natively their {@code weapon} component does it) take the stack's
 * {@code weapon.item_damage_per_attack} instead when it has one.
 */
@Mixin({SwordItem.class, DiggerItem.class, TridentItem.class, MaceItem.class})
public abstract class WeaponDamageMixin {
    @WrapOperation(method = "postHurtEnemy",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;hurtAndBreak(ILnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/entity/EquipmentSlot;)V"))
    private void vbp$weaponDamage(ItemStack stack, int amount, LivingEntity entity, EquipmentSlot slot, Operation<Void> original) {
        Weapon weapon = NativeComponents.get(stack, NativeComponents.WEAPON);
        original.call(stack, weapon != null ? weapon.itemDamagePerAttack() : amount, entity, slot);
    }
}
