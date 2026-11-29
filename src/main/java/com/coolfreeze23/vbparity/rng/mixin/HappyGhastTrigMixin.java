package com.coolfreeze23.vbparity.rng.mixin;

import com.blackgear.vanillabackport.common.level.entities.mob.animal.happy_ghast.HappyGhast;
import com.coolfreeze23.vbparity.rng.NativeMth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** AI-SLF-D2: native double-precision trig in the ridden input (pitch split into forward and up). */
@Mixin(value = HappyGhast.class, remap = false)
public abstract class HappyGhastTrigMixin {
    @Redirect(method = "getRiddenInput", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/Mth;sin(F)F"))
    private float vbp$nativeSin(float x) {
        return NativeMth.sin(x);
    }

    @Redirect(method = "getRiddenInput", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/Mth;cos(F)F"))
    private float vbp$nativeCos(float x) {
        return NativeMth.cos(x);
    }
}
