package com.coolfreeze23.vbparity.rng.mixin;

import com.blackgear.vanillabackport.common.level.items.NautilusArmorItem;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.world.item.AnimalArmorItem;
import net.minecraft.world.item.ArmorItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * p2-data residue: native Item.Properties.horseArmor / wolfArmor / nautilusArmor add no {@code enchantable} component,
 * so animal armour has enchantment value 0; 1.21.1 ArmorItem returns the material's (leather 15, iron 9, ...). VB's
 * nautilus armour always (VB content); vanilla horse and wolf armour with native_item_components.
 */
@Mixin(ArmorItem.class)
public abstract class ArmorEnchantabilityMixin {
    @Inject(method = "getEnchantmentValue", at = @At("HEAD"), cancellable = true)
    private void vbp$noAnimalArmorEnchantability(CallbackInfoReturnable<Integer> cir) {
        Object self = this;
        if (self instanceof NautilusArmorItem || self instanceof AnimalArmorItem && ParityConfig.NATIVE_ITEM_COMPONENTS.get()) {
            cir.setReturnValue(0);
        }
    }
}
