package com.coolfreeze23.vbparity.vblocks.mixin;

import com.coolfreeze23.vbparity.vblocks.NativeBlockTags;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** VBLK-D02: the brewing stand menu's fuel slot also takes #brewing_fuel. */
@Mixin(targets = "net.minecraft.world.inventory.BrewingStandMenu$FuelSlot")
public abstract class BrewingFuelSlotTagMixin {
    @WrapOperation(method = "mayPlaceItem", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;is(Lnet/minecraft/world/item/Item;)Z"))
    private static boolean vbp$slotFuel(ItemStack stack, Item item, Operation<Boolean> original) {
        return item == Items.BLAZE_POWDER ? original.call(stack, item) || stack.is(NativeBlockTags.BREWING_FUEL) : original.call(stack, item);
    }
}
