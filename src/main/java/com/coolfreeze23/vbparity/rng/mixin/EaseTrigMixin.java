package com.coolfreeze23.vbparity.rng.mixin;

import com.blackgear.vanillabackport.core.util.Ease;
import com.coolfreeze23.vbparity.rng.NativeMth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** AI-SLF-D2: native double-precision trig in the sine easings (net.minecraft.util.Ease). */
@Mixin(value = Ease.class, remap = false)
public abstract class EaseTrigMixin {
    @Redirect(method = "inSine", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/Mth;cos(F)F"))
    private static float vbp$nativeCosIn(float x) {
        return NativeMth.cos(x);
    }

    @Redirect(method = "outSine", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/Mth;sin(F)F"))
    private static float vbp$nativeSinOut(float x) {
        return NativeMth.sin(x);
    }

    @Redirect(method = "inOutSine", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/Mth;cos(F)F"))
    private static float vbp$nativeCosInOut(float x) {
        return NativeMth.cos(x);
    }
}
