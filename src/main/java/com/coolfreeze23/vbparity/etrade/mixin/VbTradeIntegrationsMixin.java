package com.coolfreeze23.vbparity.etrade.mixin;

import com.blackgear.platform.common.integration.TradeIntegration;
import com.blackgear.vanillabackport.common.integrations.TradeIntegrations;
import com.coolfreeze23.vbparity.etrade.trade.NativeWanderingTrades;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.npc.VillagerTrades;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Records VB's wandering trader listings: the native trade data already holds them, so they are not added twice. */
@Mixin(TradeIntegrations.class)
public abstract class VbTradeIntegrationsMixin {
    @WrapOperation(method = "bootstrap", at = @At(value = "INVOKE",
        target = "Lcom/blackgear/platform/common/integration/TradeIntegration$Event;registerWandererTrade(Z[Lnet/minecraft/world/entity/npc/VillagerTrades$ItemListing;)V"))
    private static void vbp$recordWandererTrades(TradeIntegration.Event event, boolean rare, VillagerTrades.ItemListing[] listings,
                                                 Operation<Void> original) {
        NativeWanderingTrades.markCovered(listings);
        original.call(event, rare, listings);
    }
}
