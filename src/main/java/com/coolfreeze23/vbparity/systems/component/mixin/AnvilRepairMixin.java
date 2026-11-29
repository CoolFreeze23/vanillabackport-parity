package com.coolfreeze23.vbparity.systems.component.mixin;

import com.coolfreeze23.vbparity.systems.component.NativeComponents;
import com.coolfreeze23.vbparity.systems.component.type.SimpleComponents.Repairable;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Native {@code ItemStack.isValidRepairItem}: an item with {@code repairable} is repaired by exactly those items. */
@Mixin(AnvilMenu.class)
public abstract class AnvilRepairMixin {
    @WrapOperation(method = "createResult",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/Item;isValidRepairItem(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;)Z"))
    private boolean vbp$repairable(Item item, ItemStack stack, ItemStack repair, Operation<Boolean> original) {
        Repairable repairable = NativeComponents.get(stack, NativeComponents.REPAIRABLE);
        return repairable != null ? repairable.isValidRepairItem(repair) : original.call(item, stack, repair);
    }
}
