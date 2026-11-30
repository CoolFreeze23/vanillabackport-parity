package com.coolfreeze23.vbparity.rdata.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.advancements.critereon.InventoryChangeTrigger;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * DATA-A04: {@code inventory_changed} counts 43 player slots, as natively (36 + feet, legs, chest, head, offhand, body,
 * saddle). The body and saddle slots are always empty for a player, so the empty count is 2 higher than 1.21.1's.
 */
@Mixin(InventoryChangeTrigger.class)
public abstract class InventoryChangeSlotsMixin {
    @ModifyArg(method = "trigger(Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/world/entity/player/Inventory;Lnet/minecraft/world/item/ItemStack;)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/advancements/critereon/InventoryChangeTrigger;trigger(Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/world/entity/player/Inventory;Lnet/minecraft/world/item/ItemStack;III)V"),
        index = 4)
    private int vbp$bodyAndSaddle(int empty) {
        return ParityConfig.on(ParityConfig.NATIVE_INVENTORY_SLOT_COUNT) ? empty + 2 : empty;
    }
}
