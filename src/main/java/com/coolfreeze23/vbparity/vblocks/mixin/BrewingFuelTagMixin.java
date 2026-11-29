package com.coolfreeze23.vbparity.vblocks.mixin;

import com.coolfreeze23.vbparity.vblocks.NativeBlockTags;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BrewingStandBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** VBLK-D02: brewing stands also burn #brewing_fuel (1.21.1: blaze powder only). */
@Mixin(BrewingStandBlockEntity.class)
public abstract class BrewingFuelTagMixin {
    @WrapOperation(method = "serverTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;is(Lnet/minecraft/world/item/Item;)Z"))
    private static boolean vbp$tickFuel(ItemStack stack, Item item, Operation<Boolean> original) {
        return item == Items.BLAZE_POWDER ? original.call(stack, item) || stack.is(NativeBlockTags.BREWING_FUEL) : original.call(stack, item);
    }

    @WrapOperation(method = "canPlaceItem", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;is(Lnet/minecraft/world/item/Item;)Z"))
    private boolean vbp$slotFuel(ItemStack stack, Item item, Operation<Boolean> original) {
        return item == Items.BLAZE_POWDER ? original.call(stack, item) || stack.is(NativeBlockTags.BREWING_FUEL) : original.call(stack, item);
    }
}
