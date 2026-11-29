package com.coolfreeze23.vbparity.animals.mount.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.animal.horse.Llama;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * PAS-BE-02: native mounts pass the fall on (propagateFallToPassengers): each direct rider runs its own fall damage
 * (own safe fall, Feather Falling, sound), instead of every indirect passenger taking the mount damage.
 */
@Mixin(AbstractHorse.class)
public abstract class HorseFallDamageMixin {
    @WrapOperation(method = "causeFallDamage", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/animal/horse/AbstractHorse;isVehicle()Z"))
    private boolean vbp$propagateFall(AbstractHorse self, Operation<Boolean> original, @Local(argsOnly = true, ordinal = 0) float fallDistance,
                                      @Local(argsOnly = true, ordinal = 1) float multiplier, @Local(argsOnly = true) DamageSource source) {
        if (!ParityConfig.NATIVE_MOUNT_FALL_DAMAGE.get()) {
            return original.call(self);
        }
        if (original.call(self)) {
            for (Entity passenger : java.util.List.copyOf(self.getPassengers())) {
                passenger.causeFallDamage(fallDistance, multiplier, source);
            }
        }
        return false;
    }
}
