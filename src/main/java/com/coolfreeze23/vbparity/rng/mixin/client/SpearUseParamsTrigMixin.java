package com.coolfreeze23.vbparity.rng.mixin.client;

import com.coolfreeze23.vbparity.rng.NativeMth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** AI-SLF-D2: native double-precision trig in the spear use sway. */
@Mixin(targets = "com.blackgear.vanillabackport.common.level.items.spear.SpearAnimations$UseParams", remap = false)
public abstract class SpearUseParamsTrigMixin {
    @Redirect(method = "fromKineticWeapon", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/Mth;sin(F)F"))
    private static float vbp$nativeSin(float x) {
        return NativeMth.sin(x);
    }
}
