package com.coolfreeze23.vbparity.rng.mixin;

import com.coolfreeze23.vbparity.rng.NativeMth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** AI-SLF-D2: native double-precision trig in isLookingAtMe (gaze checks). */
@Mixin(targets = "com.blackgear.vanillabackport.core.util.WorldUtilities$EntityUtils", remap = false)
public abstract class EntityUtilsTrigMixin {
    @Redirect(method = "isLookingAtMe", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getViewVector(F)Lnet/minecraft/world/phys/Vec3;"))
    private static Vec3 vbp$nativeView(LivingEntity entity, float a) {
        return NativeMth.viewVector(entity, a);
    }
}
