package com.coolfreeze23.vbparity.rng.mixin.client;

import com.blackgear.vanillabackport.client.level.model.entity.happy_ghast.HappyGhastModel;
import com.coolfreeze23.vbparity.rng.NativeMth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** AI-SLF-D2: native double-precision trig in the happy ghast tentacle swing. */
@Mixin(value = HappyGhastModel.class, remap = false)
public abstract class HappyGhastModelTrigMixin {
    @Redirect(method = "setupAnim", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/Mth;sin(F)F"))
    private float vbp$nativeSin(float x) {
        return NativeMth.sin(x);
    }
}
