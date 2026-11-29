package com.coolfreeze23.vbparity.player.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.component.DataComponents;
import net.minecraft.recipebook.ServerPlaceRecipe;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * VP-IC06 (native_recipe_book_placement): the current game's findSlotMatchingCraftingIngredient. Recipe-book filling
 * takes any stack of the item that is usable for crafting (not damaged, enchanted or renamed), whatever its other
 * components, and never mixes two component sets in one grid slot.
 */
@Mixin(ServerPlaceRecipe.class)
public abstract class ServerPlaceRecipeMixin {
    @WrapOperation(method = "moveItemToGrid", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Inventory;findSlotMatchingUnusedItem(Lnet/minecraft/world/item/ItemStack;)I"))
    private int vbp$matchingIngredient(Inventory inventory, ItemStack wanted, Operation<Integer> original, @Local(argsOnly = true) Slot slot) {
        if (!ParityConfig.NATIVE_RECIPE_BOOK_PLACEMENT.get()) {
            return original.call(inventory, wanted);
        }
        ItemStack existing = slot.getItem();
        for (int i = 0; i < inventory.items.size(); i++) {
            ItemStack stack = inventory.items.get(i);
            if (!stack.isEmpty() && stack.is(wanted.getItem()) && !stack.isDamaged() && !stack.isEnchanted() && !stack.has(DataComponents.CUSTOM_NAME)
                && (existing.isEmpty() || ItemStack.isSameItemSameComponents(existing, stack))) {
                return i;
            }
        }
        return -1;
    }
}
