package com.coolfreeze23.vbparity.animals.mount.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.world.entity.animal.goat.Goat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** PAS-BE-14: native kids keep their horn flags across the age boundary and can not drop horns. */
@Mixin(Goat.class)
public abstract class GoatNativeMixin {
    @WrapWithCondition(method = "ageBoundaryReached", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/animal/goat/Goat;removeHorns()V"))
    private boolean vbp$keepHornsAsKid(Goat self) {
        return !ParityConfig.NATIVE_GOAT_HORNS.get();
    }

    @WrapWithCondition(method = "ageBoundaryReached", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/animal/goat/Goat;addHorns()V"))
    private boolean vbp$noRegrow(Goat self) {
        return !ParityConfig.NATIVE_GOAT_HORNS.get();
    }

    @Inject(method = "dropHorn", at = @At("HEAD"), cancellable = true)
    private void vbp$kidsKeepHorns(CallbackInfoReturnable<Boolean> cir) {
        if (ParityConfig.NATIVE_GOAT_HORNS.get() && ((Goat) (Object) this).isBaby()) {
            cir.setReturnValue(false);
        }
    }
}
