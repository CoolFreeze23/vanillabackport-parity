package com.coolfreeze23.vbparity.systems.component.mixin;

import com.coolfreeze23.vbparity.systems.component.NativeComponents;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.item.crafting.ArmorDyeRecipe;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.FireworkStarFadeRecipe;
import net.minecraft.world.item.crafting.FireworkStarRecipe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Native dye recipes ({@code DyeRecipe}, {@code FireworkStarRecipe}, {@code FireworkStarFadeRecipe}): the colour of each
 * dye ingredient is its {@code dye} component. The 1.21.1 recipes read the dye item's own colour; here each dye stack in
 * the grid is mapped to its component colour in grid order.
 */
@Mixin({ArmorDyeRecipe.class, FireworkStarRecipe.class, FireworkStarFadeRecipe.class})
public abstract class DyeRecipesMixin {
    @Unique
    private static final ThreadLocal<Deque<DyeColor>> VBP_COLORS = ThreadLocal.withInitial(ArrayDeque::new);

    @Unique
    private static DyeColor vbp$color(ItemStack stack, DyeItem item) {
        DyeColor dye = NativeComponents.get(stack, NativeComponents.DYE);
        return dye != null ? dye : item.getDyeColor();
    }

    @Inject(method = "assemble(Lnet/minecraft/world/item/crafting/CraftingInput;Lnet/minecraft/core/HolderLookup$Provider;)Lnet/minecraft/world/item/ItemStack;",
        at = @At("HEAD"))
    private void vbp$collectDyes(CraftingInput input, net.minecraft.core.HolderLookup.Provider registries, CallbackInfoReturnable<ItemStack> cir) {
        Deque<DyeColor> colors = VBP_COLORS.get();
        colors.clear();
        for (int i = 0; i < input.size(); i++) {
            ItemStack stack = input.getItem(i);
            if (stack.getItem() instanceof DyeItem item) {
                colors.add(vbp$color(stack, item));
            }
        }
    }

    @WrapOperation(method = "assemble(Lnet/minecraft/world/item/crafting/CraftingInput;Lnet/minecraft/core/HolderLookup$Provider;)Lnet/minecraft/world/item/ItemStack;",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/DyeItem;getDyeColor()Lnet/minecraft/world/item/DyeColor;"), require = 0)
    private DyeColor vbp$fireworkDye(DyeItem item, Operation<DyeColor> original) {
        DyeColor next = VBP_COLORS.get().poll();
        return next != null ? next : original.call(item);
    }

    @WrapOperation(method = "assemble(Lnet/minecraft/world/item/crafting/CraftingInput;Lnet/minecraft/core/HolderLookup$Provider;)Lnet/minecraft/world/item/ItemStack;",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/component/DyedItemColor;applyDyes(Lnet/minecraft/world/item/ItemStack;Ljava/util/List;)Lnet/minecraft/world/item/ItemStack;"),
        require = 0)
    private ItemStack vbp$armorDye(ItemStack target, List<DyeItem> dyes, Operation<ItemStack> original) {
        List<DyeItem> mapped = new ArrayList<>();
        for (DyeColor color : VBP_COLORS.get()) {
            mapped.add(DyeItem.byColor(color));
        }
        return original.call(target, mapped.size() == dyes.size() ? mapped : dyes);
    }
}
