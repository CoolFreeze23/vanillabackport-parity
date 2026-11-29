package com.coolfreeze23.vbparity.systems.component.mixin;

import com.coolfreeze23.vbparity.systems.component.NativeEquip;
import com.coolfreeze23.vbparity.systems.component.type.Equippable;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.CommonHooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;

/**
 * Native {@code LivingEntity.doHurtEquipment} (NeoForge moved the loop into {@code CommonHooks.onArmorHurt}): a worn item
 * with {@code equippable} is damaged when hurt if it says {@code damage_on_hurt} and is damageable; without the
 * component the 1.21.1 armor rule stays.
 */
@Mixin(CommonHooks.class)
public abstract class CommonHooksArmorMixin {
    @WrapOperation(method = "onArmorHurt", constant = @Constant(classValue = ArmorItem.class))
    private static boolean vbp$nativeDamageOnHurt(Object item, Operation<Boolean> original, @Local(ordinal = 0) ItemStack piece) {
        Equippable equippable = NativeEquip.equippable(piece);
        if (equippable != null) {
            return equippable.damageOnHurt() && piece.isDamageableItem();
        }
        return original.call(item);
    }
}
