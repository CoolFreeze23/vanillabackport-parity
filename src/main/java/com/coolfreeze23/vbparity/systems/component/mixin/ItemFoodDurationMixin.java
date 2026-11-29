package com.coolfreeze23.vbparity.systems.component.mixin;

import com.coolfreeze23.vbparity.systems.component.NativeDefaults;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The 1.21.1 eat time comes from the item's 1.21.1 food values (see FoodSplitMixin). */
@Mixin(Item.class)
public abstract class ItemFoodDurationMixin {
    @WrapOperation(method = "getUseDuration", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/food/FoodProperties;eatDurationTicks()I"))
    private int vbp$legacyEatTime(FoodProperties food, Operation<Integer> original, @Local(argsOnly = true) ItemStack stack) {
        return original.call(NativeDefaults.legacyFood(stack, food));
    }
}
