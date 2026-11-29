package com.coolfreeze23.vbparity.rng.mixin;

import com.coolfreeze23.vbparity.rng.NativeMth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** AI-SLF-D2: native double-precision trig in Vec2 rotation and local-coordinate rotation (native Vec2.rotate, Vec3.applyLocalCoordinatesToRotation). */
@Mixin(targets = "com.blackgear.vanillabackport.core.util.Utilities$VectorUtils", remap = false)
public abstract class VectorUtilsTrigMixin {
    @Redirect(method = "rotate", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/Mth;sin(F)F"))
    private static float vbp$nativeSinRotate(float x) {
        return NativeMth.sin(x);
    }

    @Redirect(method = "rotate", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/Mth;cos(F)F"))
    private static float vbp$nativeCosRotate(float x) {
        return NativeMth.cos(x);
    }

    @Redirect(method = "applyLocalCoordinatesToRotation", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/Mth;sin(F)F"))
    private static float vbp$nativeSinLocal(float x) {
        return NativeMth.sin(x);
    }

    @Redirect(method = "applyLocalCoordinatesToRotation", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/Mth;cos(F)F"))
    private static float vbp$nativeCosLocal(float x) {
        return NativeMth.cos(x);
    }
}
