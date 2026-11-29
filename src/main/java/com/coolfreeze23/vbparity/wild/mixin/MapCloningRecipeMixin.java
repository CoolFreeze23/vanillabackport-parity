package com.coolfreeze23.vbparity.wild.mixin;

import com.coolfreeze23.vbparity.wild.map.NativeMaps;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.MapCloningRecipe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * WILD-12 / WILD-13: native map cloning is a transmute recipe over #clonable_maps (filled_map and the native map items);
 * the copy keeps the item and its components, as 1.21.1's copyWithCount does. 1.21.1 tests filled_map only.
 */
@Mixin(MapCloningRecipe.class)
public abstract class MapCloningRecipeMixin {
    @WrapOperation(method = {"matches", "assemble"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;is(Lnet/minecraft/world/item/Item;)Z"))
    private boolean vbp$clonableMaps(ItemStack stack, Item item, Operation<Boolean> original) {
        return original.call(stack, item) || item == Items.FILLED_MAP && NativeMaps.isNativeMap(stack) && stack.is(NativeMaps.CLONABLE_MAPS);
    }
}
