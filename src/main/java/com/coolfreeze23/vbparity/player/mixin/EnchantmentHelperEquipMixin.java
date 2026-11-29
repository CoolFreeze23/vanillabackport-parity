package com.coolfreeze23.vbparity.player.mixin;

import com.coolfreeze23.vbparity.player.LocationEffects;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * VP-EN04: while LivingEntity.collectEquipmentChanges runs, its per-attribute-modifier calls of the item location
 * effects are skipped; the mixin on LivingEntity runs them once per item afterwards.
 */
@Mixin(EnchantmentHelper.class)
public abstract class EnchantmentHelperEquipMixin {
    @Inject(method = "stopLocationBasedEffects(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/entity/EquipmentSlot;)V", at = @At("HEAD"), cancellable = true)
    private static void vbp$skipPerModifierStop(ItemStack stack, LivingEntity entity, EquipmentSlot slot, CallbackInfo ci) {
        if (((LocationEffects.Holder) entity).vbp$collectingEquipment()) {
            ci.cancel();
        }
    }

    @Inject(method = "runLocationChangedEffects(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/entity/EquipmentSlot;)V", at = @At("HEAD"), cancellable = true)
    private static void vbp$skipPerModifierRun(ServerLevel level, ItemStack stack, LivingEntity entity, EquipmentSlot slot, CallbackInfo ci) {
        if (((LocationEffects.Holder) entity).vbp$collectingEquipment()) {
            ci.cancel();
        }
    }
}
