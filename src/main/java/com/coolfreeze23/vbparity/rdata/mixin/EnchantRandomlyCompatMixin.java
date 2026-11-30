package com.coolfreeze23.vbparity.rdata.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.Holder;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.storage.loot.functions.EnchantRandomlyFunction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * DATA-L03: {@code enchant_randomly} with {@code only_compatible} tests an enchanted book with native
 * {@code Enchantment.canEnchant} (its {@code supported_items}), so no enchantment fits and the book is returned
 * unchanged without a draw. NeoForge's {@code supportsEnchantment} treats an enchanted book as fitting everything.
 */
@Mixin(EnchantRandomlyFunction.class)
public abstract class EnchantRandomlyCompatMixin {
    @WrapOperation(method = "lambda$run$4", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;supportsEnchantment(Lnet/minecraft/core/Holder;)Z"))
    private static boolean vbp$nativeCompat(ItemStack stack, Holder<Enchantment> enchantment, Operation<Boolean> original) {
        if (ParityConfig.on(ParityConfig.NATIVE_ENCHANT_RANDOMLY_COMPAT) && stack.is(Items.ENCHANTED_BOOK)) {
            return enchantment.value().isSupportedItem(stack);
        }
        return original.call(stack, enchantment);
    }
}
