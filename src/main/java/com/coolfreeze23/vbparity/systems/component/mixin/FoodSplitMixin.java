package com.coolfreeze23.vbparity.systems.component.mixin;

import com.coolfreeze23.vbparity.systems.component.NativeDefaults;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * The 1.21.1 eating code (used with the switch off, and by items the native consumable path does not cover) reads the
 * item's 1.21.1 food values, since the default {@code food} component is now the native one.
 */
@Mixin({LivingEntity.class, Player.class})
public abstract class FoodSplitMixin {
    @ModifyVariable(method = "eat(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/food/FoodProperties;)Lnet/minecraft/world/item/ItemStack;",
        at = @At("HEAD"), argsOnly = true)
    private FoodProperties vbp$legacyFood(FoodProperties food, Level level, ItemStack stack) {
        return NativeDefaults.legacyFood(stack, food);
    }
}
