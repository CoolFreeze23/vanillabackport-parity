package com.coolfreeze23.vbparity.frender.mixin;

import com.coolfreeze23.vbparity.frender.culling.NativeCulling;
import net.minecraft.world.entity.projectile.AbstractHurtingProjectile;
import net.minecraft.world.entity.projectile.windcharge.WindCharge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * FIN-RENDER-12: native WindCharge.shouldRenderAtSqrDistance hides a player's wind charge for its first 2 ticks within
 * 3.5 blocks of the camera position. Breeze wind charges are never hidden natively.
 */
@Mixin(AbstractHurtingProjectile.class)
public abstract class WindChargeNearCameraMixin {
    @Inject(method = "shouldRenderAtSqrDistance", at = @At("HEAD"), cancellable = true)
    private void vbp$hideNearCamera(double distance, CallbackInfoReturnable<Boolean> cir) {
        if ((Object) this instanceof WindCharge charge && NativeCulling.hiddenNearCamera(charge, distance)) {
            cir.setReturnValue(false);
        }
    }
}
