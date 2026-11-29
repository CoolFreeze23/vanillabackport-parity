package com.coolfreeze23.vbparity.rng.mixin;

import com.coolfreeze23.vbparity.rng.NativeMth;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** AI-SLF-D2: native double-precision trig in VB's merged causeExtraKnockback (player stab knockback and push). Applied after VB's spear mixin (priority) so the merged method exists. */
@Mixin(value = Player.class, priority = 1100)
public abstract class PlayerExtraKnockbackTrigMixin {
    @Redirect(remap = false, method = "vb$causeExtraKnockback", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/Mth;sin(F)F"))
    private float vbp$nativeSin(float x) {
        return NativeMth.sin(x);
    }

    @Redirect(remap = false, method = "vb$causeExtraKnockback", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/Mth;cos(F)F"))
    private float vbp$nativeCos(float x) {
        return NativeMth.cos(x);
    }
}
