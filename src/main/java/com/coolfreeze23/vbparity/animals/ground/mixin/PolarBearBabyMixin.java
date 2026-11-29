package com.coolfreeze23.vbparity.animals.ground.mixin;

import com.coolfreeze23.vbparity.animals.ground.NativeBabyDimensions;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.animal.PolarBear;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** PAS-DS-06: native baby polar bear box, with the stand-animation height scale on top as native does. */
@Mixin(PolarBear.class)
public abstract class PolarBearBabyMixin {
    @Shadow
    private float clientSideStandAnimation;

    @Inject(method = "getDefaultDimensions", at = @At("HEAD"), cancellable = true)
    private void vbp$nativeBaby(Pose pose, CallbackInfoReturnable<EntityDimensions> cir) {
        PolarBear self = (PolarBear) (Object) this;
        if (self.isBaby() && NativeBabyDimensions.on()) {
            EntityDimensions baby = NativeBabyDimensions.POLAR_BEAR;
            cir.setReturnValue(this.clientSideStandAnimation > 0.0F ? baby.scale(1.0F, 1.0F + this.clientSideStandAnimation / 6.0F) : baby);
        }
    }
}
