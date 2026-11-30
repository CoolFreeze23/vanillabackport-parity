package com.coolfreeze23.vbparity.vui.mixin.menu;

import com.coolfreeze23.vbparity.vui.menu.NativeMenus;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.StonecutterMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.StonecutterRecipe;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Native StonecutterMenu.setupRecipeList: {@code recipesForInput = recipeAccess().stonecutterRecipes().selectByInput(item)},
 * the shared native list (recipe-id order, disabled recipes left out) on both sides. Used for a server player with the
 * channel and for a client connected to a server that sent the list; otherwise the 1.21.1 description-id order stays,
 * so the button index keeps meaning the same recipe on both ends.
 */
@Mixin(StonecutterMenu.class)
public abstract class StonecutterMenuNativeMixin {
    @Shadow
    @Final
    private Level level;

    @Unique
    private Player vbp$player;

    @Inject(method = "<init>(ILnet/minecraft/world/entity/player/Inventory;Lnet/minecraft/world/inventory/ContainerLevelAccess;)V", at = @At("TAIL"))
    private void vbp$keepPlayer(int containerId, Inventory inventory, ContainerLevelAccess access, CallbackInfo ci) {
        this.vbp$player = inventory.player;
    }

    @WrapOperation(method = "setupRecipeList", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/item/crafting/RecipeManager;getRecipesFor(Lnet/minecraft/world/item/crafting/RecipeType;Lnet/minecraft/world/item/crafting/RecipeInput;Lnet/minecraft/world/level/Level;)Ljava/util/List;"))
    private <I extends RecipeInput, T extends net.minecraft.world.item.crafting.Recipe<I>> List<RecipeHolder<T>> vbp$nativeList(
        RecipeManager manager, RecipeType<T> type, I input, Level level, Operation<List<RecipeHolder<T>>> original,
        @Local(argsOnly = true) ItemStack stack) {
        List<RecipeHolder<StonecutterRecipe>> list = NativeMenus.listFor(this.vbp$player, this.level);
        if (list == null) {
            return original.call(manager, type, input, level);
        }
        @SuppressWarnings("unchecked")
        List<RecipeHolder<T>> selected = (List<RecipeHolder<T>>) (List<?>) new ArrayList<>(NativeMenus.selectByInput(list, stack));
        return selected;
    }
}
