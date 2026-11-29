package com.coolfreeze23.vbparity.sulfur.mixin;

import com.coolfreeze23.vbparity.sulfur.TntExplodes;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.vehicle.MinecartTNT;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * SULFUR-15: native MinecartTNT with tnt_explodes off. explode() makes no explosion (and draws no power random); a primed
 * cart is discarded without one, an unprimed cart stays. primeFuse() does nothing on the server.
 */
@Mixin(MinecartTNT.class)
public abstract class MinecartTntMixin {
    @Shadow
    public abstract boolean isPrimed();

    @Inject(method = "explode(Lnet/minecraft/world/damagesource/DamageSource;D)V", at = @At("HEAD"), cancellable = true)
    private void vbp$tntExplodes(DamageSource source, double radiusModifier, CallbackInfo ci) {
        MinecartTNT self = (MinecartTNT) (Object) this;
        if (TntExplodes.disabled(self.level())) {
            if (this.isPrimed()) {
                self.discard();
            }
            ci.cancel();
        }
    }

    @Inject(method = "primeFuse", at = @At("HEAD"), cancellable = true)
    private void vbp$noFuse(CallbackInfo ci) {
        if (TntExplodes.disabled(((MinecartTNT) (Object) this).level())) {
            ci.cancel();
        }
    }
}
