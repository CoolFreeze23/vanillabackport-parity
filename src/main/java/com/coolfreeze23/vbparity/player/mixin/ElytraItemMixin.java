package com.coolfreeze23.vbparity.player.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ElytraItem;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * VP-IP04 (native_elytra_rng): the current game picks the glider slot to damage with {@code Util.getRandom(slots, random)},
 * one nextInt(1) from the entity's random every 20 glide ticks even with a single glider.
 */
@Mixin(ElytraItem.class)
public abstract class ElytraItemMixin {
    @Inject(method = "elytraFlightTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;hurtAndBreak(ILnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/entity/EquipmentSlot;)V"))
    private void vbp$slotPickDraw(ItemStack stack, LivingEntity entity, int flightTicks, CallbackInfoReturnable<Boolean> cir) {
        if (ParityConfig.NATIVE_ELYTRA_RNG.get()) {
            entity.getRandom().nextInt(1);
        }
    }
}
