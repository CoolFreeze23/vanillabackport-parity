package com.coolfreeze23.vbparity.hostile.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.world.entity.projectile.AbstractHurtingProjectile;
import net.minecraft.world.entity.projectile.Fireball;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** HOS-C19 (client view): native {@code Fireball.shouldRenderAtSqrDistance} hides a fireball for its first 2 ticks within 3.5 blocks. */
@Mixin(AbstractHurtingProjectile.class)
public abstract class FireballRenderMixin {
    @Inject(method = "shouldRenderAtSqrDistance", at = @At("HEAD"), cancellable = true)
    private void vbp$hideAtSpawn(double distance, CallbackInfoReturnable<Boolean> cir) {
        if ((Object) this instanceof Fireball fireball && fireball.tickCount < 2 && distance < 12.25F
            && ParityConfig.NATIVE_FIREBALL_RENDER.get()) {
            cir.setReturnValue(false);
        }
    }
}
