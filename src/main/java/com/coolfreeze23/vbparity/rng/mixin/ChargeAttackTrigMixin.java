package com.coolfreeze23.vbparity.rng.mixin;

import com.blackgear.vanillabackport.common.level.entities.ai.behavior.ChargeAttack;
import com.coolfreeze23.vbparity.rng.NativeMth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** AI-SLF-D2: native double-precision trig in the charge knockback direction. */
@Mixin(value = ChargeAttack.class, remap = false)
public abstract class ChargeAttackTrigMixin {
    @Redirect(method = "dealKnockback", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/Mth;sin(F)F"))
    private float vbp$nativeSin(float x) {
        return NativeMth.sin(x);
    }

    @Redirect(method = "dealKnockback", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/Mth;cos(F)F"))
    private float vbp$nativeCos(float x) {
        return NativeMth.cos(x);
    }
}
