package com.coolfreeze23.vbparity.rng.mixin.client;

import com.blackgear.vanillabackport.common.api.modules.leash_behavior.LeashFeatureRenderer;
import com.coolfreeze23.vbparity.rng.NativeMth;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** AI-SLF-D2: native double-precision trig in the rendered leash attachment points. */
@Mixin(value = LeashFeatureRenderer.class, remap = false)
public abstract class LeashFeatureRendererTrigMixin {
    @Redirect(method = "setupLeashRendering", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/Vec3;yRot(F)Lnet/minecraft/world/phys/Vec3;"))
    private Vec3 vbp$nativeYRot(Vec3 v, float radians) {
        return NativeMth.yRot(v, radians);
    }
}
