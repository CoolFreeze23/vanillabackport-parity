package com.coolfreeze23.vbparity.animals.ground.mixin;

import com.coolfreeze23.vbparity.animals.ground.NativeBabyDimensions;
import net.minecraft.world.entity.animal.camel.Camel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** PAS-DS-06: native baby camel age scale 0.6 (1.21.1: 0.45). */
@Mixin(Camel.class)
public abstract class BabyAgeScaleMixin {
    @Inject(method = "getAgeScale", at = @At("HEAD"), cancellable = true)
    private void vbp$camelAgeScale(CallbackInfoReturnable<Float> cir) {
        if (((Camel) (Object) this).isBaby() && NativeBabyDimensions.on()) {
            cir.setReturnValue(0.6F);
        }
    }
}
