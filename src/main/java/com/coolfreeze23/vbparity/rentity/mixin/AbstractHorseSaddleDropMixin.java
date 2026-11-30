package com.coolfreeze23.vbparity.rentity.mixin;

import com.coolfreeze23.vbparity.rentity.REntity;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** RES-ENT-M02: dropEquipment no longer drops the saddle (inventory slot 0); it is native SADDLE-slot equipment. */
@Mixin(AbstractHorse.class)
public abstract class AbstractHorseSaddleDropMixin {
    @WrapWithCondition(method = "dropEquipment", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/animal/horse/AbstractHorse;spawnAtLocation(Lnet/minecraft/world/item/ItemStack;)Lnet/minecraft/world/entity/item/ItemEntity;"))
    private boolean vbp$saddleNotEquipmentDrop(AbstractHorse self, ItemStack stack, @Local(ordinal = 0) int slot) {
        return !(slot == 0 && stack.is(Items.SADDLE) && REntity.on(ParityConfig.NATIVE_SADDLE_DROP));
    }
}
