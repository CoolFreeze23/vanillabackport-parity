package com.coolfreeze23.vbparity.vui.mixin.client.menu;

import com.coolfreeze23.vbparity.vui.menu.NativeMenus;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.gui.screens.inventory.HorseInventoryScreen;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Native HorseInventoryScreen.shouldRenderSaddleSlot / shouldRenderArmorSlot: the same rules as the menu's slots. */
@Mixin(HorseInventoryScreen.class)
public abstract class HorseInventoryScreenSlotsMixin {
    @WrapOperation(method = "renderBg", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/animal/horse/AbstractHorse;isSaddleable()Z"))
    private boolean vbp$saddleSlot(AbstractHorse horse, Operation<Boolean> original) {
        return NativeMenus.on() ? NativeMenus.saddleSlotActive(horse) : original.call(horse);
    }

    @WrapOperation(method = "renderBg", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/animal/horse/AbstractHorse;canUseSlot(Lnet/minecraft/world/entity/EquipmentSlot;)Z"))
    private boolean vbp$armorSlot(AbstractHorse horse, EquipmentSlot slot, Operation<Boolean> original) {
        return NativeMenus.on() && slot == EquipmentSlot.BODY ? NativeMenus.armorSlotActive(horse) : original.call(horse, slot);
    }
}
