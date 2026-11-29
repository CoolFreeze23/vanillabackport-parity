package com.coolfreeze23.vbparity.etrade.mixin;

import com.coolfreeze23.vbparity.etrade.trade.NativeWanderingTrades;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.WanderingTrader;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** AI-VAR-D1 / ED-1: native offers (2 buying + 2 uncommon + 5 common from per-world random sequences). */
@Mixin(WanderingTrader.class)
public abstract class WanderingTraderMixin {
    @Inject(method = "updateTrades", at = @At("HEAD"), cancellable = true)
    private void vbp$nativeTrades(CallbackInfo ci) {
        WanderingTrader self = (WanderingTrader) (Object) this;
        if (ParityConfig.NATIVE_WANDERING_TRADER.get() && self.level() instanceof ServerLevel level) {
            NativeWanderingTrades.updateTrades(self, level);
            ci.cancel();
        }
    }
}
