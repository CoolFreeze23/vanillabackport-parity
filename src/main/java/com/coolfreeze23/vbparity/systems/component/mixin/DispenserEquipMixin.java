package com.coolfreeze23.vbparity.systems.component.mixin;

import com.coolfreeze23.vbparity.systems.component.NativeEquip;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.core.dispenser.DispenseItemBehavior;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DispenserBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Native {@code DispenserBlock.getDefaultDispenseMethod}: an item with no registered behaviour and an {@code equippable}
 * component is equipped onto the entity in front. It comes before the sulfur-cube feeding, as natively.
 */
@Mixin(DispenserBlock.class)
public abstract class DispenserEquipMixin {
    @ModifyReturnValue(method = "getDispenseMethod", at = @At("RETURN"))
    private DispenseItemBehavior vbp$nativeEquipmentDispense(DispenseItemBehavior behavior, Level level, ItemStack stack) {
        if (behavior != DispenseItemBehavior.NOOP && stack.isItemEnabled(level.enabledFeatures())
            && !DispenserBlock.DISPENSER_REGISTRY.containsKey(stack.getItem()) && NativeEquip.equippable(stack) != null) {
            return NativeEquip.DISPENSE;
        }
        return behavior;
    }
}
