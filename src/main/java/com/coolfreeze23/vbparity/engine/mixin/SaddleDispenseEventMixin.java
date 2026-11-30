package com.coolfreeze23.vbparity.engine.mixin;

import com.coolfreeze23.vbparity.engine.EquipEvents;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Saddleable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.gameevent.GameEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * ENG-D02: native dispensers equip a saddle through EquipmentDispenseItemBehavior (setItemSlot), which emits EQUIP from the
 * mount. Horses and nautiluses emit it from their saddle slot; pigs and striders get it here.
 */
@Mixin(targets = "net.minecraft.core.dispenser.DispenseItemBehavior$3")
public abstract class SaddleDispenseEventMixin {
    @WrapOperation(method = "execute", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/Saddleable;equipSaddle(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/sounds/SoundSource;)V"))
    private void vbp$equipEvent(Saddleable target, ItemStack stack, SoundSource source, Operation<Void> original) {
        original.call(target, stack, source);
        if (EquipEvents.on() && target instanceof Entity entity && !EquipEvents.inventorySaddle(entity) && !entity.level().isClientSide()) {
            entity.gameEvent(GameEvent.EQUIP);
        }
    }
}
