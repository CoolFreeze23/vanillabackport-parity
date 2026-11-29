package com.coolfreeze23.vbparity.village.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.trading.Merchant;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * PAS-VT-05: native {@code MerchantMenu.stillValid} asks {@code AbstractVillager.stillValid}: the trading player, the
 * merchant alive, and within entity interaction range + 4.
 */
@Mixin(MerchantMenu.class)
public abstract class MerchantMenuMixin {
    @Shadow
    @Final
    private Merchant trader;

    @Inject(method = "stillValid", at = @At("HEAD"), cancellable = true)
    private void vbp$range(Player player, CallbackInfoReturnable<Boolean> cir) {
        if (ParityConfig.NATIVE_MERCHANT_RANGE.get() && this.trader instanceof AbstractVillager villager) {
            cir.setReturnValue(villager.getTradingPlayer() == player && villager.isAlive() && player.canInteractWithEntity(villager, 4.0));
        }
    }
}
