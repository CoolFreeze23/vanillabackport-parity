package com.coolfreeze23.vbparity.player.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;
import net.minecraft.world.inventory.StonecutterMenu;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.StonecutterRecipe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * VP-IC07 (native_stonecutter_order): stonecutter buttons in recipe id order (the current game's id-sorted recipe map),
 * not by result description id. Runs on both sides so the button index means the same recipe.
 */
@Mixin(StonecutterMenu.class)
public abstract class InventoryRecipeMixins {
    @ModifyExpressionValue(method = "setupRecipeList", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/crafting/RecipeManager;getRecipesFor(Lnet/minecraft/world/item/crafting/RecipeType;Lnet/minecraft/world/item/crafting/RecipeInput;Lnet/minecraft/world/level/Level;)Ljava/util/List;"))
    private List<RecipeHolder<StonecutterRecipe>> vbp$idOrder(List<RecipeHolder<StonecutterRecipe>> recipes) {
        if (!ParityConfig.NATIVE_STONECUTTER_ORDER.get()) {
            return recipes;
        }
        return recipes.stream().sorted(Comparator.comparing(RecipeHolder::id)).collect(Collectors.toList());
    }
}
