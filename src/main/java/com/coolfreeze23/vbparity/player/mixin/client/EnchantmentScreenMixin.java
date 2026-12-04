package com.coolfreeze23.vbparity.player.mixin.client;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import java.util.Optional;
import net.minecraft.client.gui.screens.inventory.EnchantmentScreen;
import net.minecraft.core.Holder;
import net.minecraft.world.inventory.EnchantmentMenu;
import net.minecraft.world.item.enchantment.Enchantment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * VP-EN12 (native_enchant_screen): a table slot with a cost but no enchantment (clue -1) is drawn like any other offer
 * and shows no tooltip, as in the current game; NeoForge drew it disabled with a "limited enchantability" tooltip.
 */
@Mixin(EnchantmentScreen.class)
public abstract class EnchantmentScreenMixin {
    @ModifyExpressionValue(method = "renderBg", at = @At(value = "FIELD", target = "Lnet/minecraft/world/inventory/EnchantmentMenu;enchantClue:[I"))
    private int[] vbp$noDisabledEmptySlot(int[] clues) {
        if (!ParityConfig.NATIVE_ENCHANT_SCREEN.get()) {
            return clues;
        }
        int[] copy = java.util.Arrays.copyOf(clues, clues.length); // not clone(): array-owner calls break Mixin 0.15
        for (int i = 0; i < copy.length; i++) {
            if (copy[i] == -1) {
                copy[i] = 0;
            }
        }
        return copy;
    }

    @ModifyExpressionValue(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/inventory/EnchantmentScreen;isHovering(IIIIDD)Z"))
    private boolean vbp$noEmptyClueTooltip(boolean hovering, @Local Optional<Holder.Reference<Enchantment>> clue) {
        return hovering && (clue.isPresent() || !ParityConfig.NATIVE_ENCHANT_SCREEN.get());
    }
}
