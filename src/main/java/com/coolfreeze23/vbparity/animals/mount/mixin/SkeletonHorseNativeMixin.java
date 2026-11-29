package com.coolfreeze23.vbparity.animals.mount.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.animal.horse.SkeletonHorse;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** PAS-BE-06: a named or otherwise persistent trap horse never despawns. */
@Mixin(SkeletonHorse.class)
public abstract class SkeletonHorseNativeMixin {
    @WrapOperation(method = "aiStep", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/animal/horse/SkeletonHorse;isTrap()Z"))
    private boolean vbp$persistentStays(SkeletonHorse self, Operation<Boolean> original) {
        return original.call(self) && !(ParityConfig.NATIVE_SKELETON_HORSE.get() && self.isPersistenceRequired());
    }
}
