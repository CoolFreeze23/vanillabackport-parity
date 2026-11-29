package com.coolfreeze23.vbparity.rng.mixin.client;

import com.blackgear.vanillabackport.client.api.modules.end_flashes.EndFlashState;
import com.coolfreeze23.vbparity.rng.NativeMth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** AI-SLF-D2: native double-precision trig in the End flash intensity curve. */
@Mixin(value = EndFlashState.class, remap = false)
public abstract class EndFlashStateTrigMixin {
    @Redirect(method = "calculateIntensity", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/Mth;sin(F)F"))
    private float vbp$nativeSin(float x) {
        return NativeMth.sin(x);
    }
}
