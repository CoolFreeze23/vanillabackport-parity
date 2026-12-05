package com.coolfreeze23.vbparity.frender.mixin;

import com.coolfreeze23.vbparity.frender.culling.NativeCulling;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.EyeOfEnder;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * FIN-RENDER-12: native ThrowableProjectile and EyeOfEnder.shouldRenderAtSqrDistance hide a new projectile for its first
 * 2 ticks within 3.5 blocks of the camera position (1.21.1's ThrownItemRenderer measured from the camera entity instead).
 */
@Mixin({ThrowableProjectile.class, EyeOfEnder.class})
public abstract class NearCameraProjectileMixin {
    @Inject(method = "shouldRenderAtSqrDistance", at = @At("HEAD"), cancellable = true)
    private void vbp$hideNearCamera(double distance, CallbackInfoReturnable<Boolean> cir) {
        if (NativeCulling.hiddenNearCamera((Entity) (Object) this, distance)) {
            cir.setReturnValue(false);
        }
    }
}
