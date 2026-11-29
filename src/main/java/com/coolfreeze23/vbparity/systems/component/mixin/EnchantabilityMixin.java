package com.coolfreeze23.vbparity.systems.component.mixin;

import com.coolfreeze23.vbparity.systems.component.NativeComponents;
import com.coolfreeze23.vbparity.systems.component.type.SimpleComponents.Enchantable;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Native {@code EnchantmentHelper.getEnchantmentCost / selectEnchantment}: the enchantment value is the {@code enchantable} component's. */
@Mixin(EnchantmentHelper.class)
public abstract class EnchantabilityMixin {
    @WrapOperation(method = {"getEnchantmentCost", "selectEnchantment"},
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;getEnchantmentValue()I"))
    private static int vbp$enchantableValue(ItemStack stack, Operation<Integer> original) {
        Enchantable enchantable = NativeComponents.get(stack, NativeComponents.ENCHANTABLE);
        return enchantable != null ? enchantable.value() : original.call(stack);
    }
}
