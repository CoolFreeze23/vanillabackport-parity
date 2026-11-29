package com.coolfreeze23.vbparity.rng.mixin;

import com.blackgear.vanillabackport.common.api.modules.leash_behavior.LeashPhysics;
import com.coolfreeze23.vbparity.rng.NativeMth;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** AI-SLF-D2: native double-precision trig in the leash attachment point rotation. */
@Mixin(value = LeashPhysics.class, remap = false)
public abstract class LeashPhysicsTrigMixin {
    @Redirect(method = "computeElasticInteraction", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/Vec3;yRot(F)Lnet/minecraft/world/phys/Vec3;"))
    private static Vec3 vbp$nativeYRot(Vec3 v, float radians) {
        return NativeMth.yRot(v, radians);
    }
}
