package com.coolfreeze23.vbparity.rng.mixin.client;

import com.blackgear.vanillabackport.client.api.modules.end_flashes.DirectionalSoundInstance;
import com.coolfreeze23.vbparity.rng.NativeMth;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** AI-SLF-D2: native double-precision trig in the End flash sound direction. */
@Mixin(value = DirectionalSoundInstance.class, remap = false)
public abstract class DirectionalSoundInstanceTrigMixin {
    @Redirect(method = "setPosition", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/Vec3;directionFromRotation(FF)Lnet/minecraft/world/phys/Vec3;"))
    private Vec3 vbp$nativeDirection(float xRot, float yRot) {
        return NativeMth.directionFromRotation(xRot, yRot);
    }
}
