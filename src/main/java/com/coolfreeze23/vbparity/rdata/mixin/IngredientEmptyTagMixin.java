package com.coolfreeze23.vbparity.rdata.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.StackedContents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * DATA-R03: an empty tag in an ingredient matches nothing, as native {@code input.is(holderSet)}. NeoForge lists a
 * named Barrier ("Empty Tag: …") for an empty tag; that placeholder no longer matches in {@code test} and is left out of
 * the stacking ids that shapeless matching uses. A real barrier value in the same ingredient still matches.
 */
@Mixin(Ingredient.class)
public abstract class IngredientEmptyTagMixin {
    @Unique
    private static boolean vbp$placeholder(ItemStack stack) {
        if (stack.getItem() != Items.BARRIER) {
            return false;
        }
        Component name = stack.get(DataComponents.CUSTOM_NAME);
        return name != null && name.getString().startsWith("Empty Tag: ");
    }

    @WrapOperation(method = "test(Lnet/minecraft/world/item/ItemStack;)Z", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/item/ItemStack;is(Lnet/minecraft/world/item/Item;)Z"))
    private boolean vbp$skipPlaceholder(ItemStack value, Item item, Operation<Boolean> original) {
        if (ParityConfig.on(ParityConfig.NATIVE_EMPTY_TAG_INGREDIENTS) && vbp$placeholder(value)) {
            return false;
        }
        return original.call(value, item);
    }

    @WrapOperation(method = "getStackingIds", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/player/StackedContents;getStackingIndex(Lnet/minecraft/world/item/ItemStack;)I"))
    private int vbp$noPlaceholderIndex(ItemStack value, Operation<Integer> original) {
        if (ParityConfig.on(ParityConfig.NATIVE_EMPTY_TAG_INGREDIENTS) && vbp$placeholder(value)) {
            return -1;
        }
        return original.call(value);
    }
}
