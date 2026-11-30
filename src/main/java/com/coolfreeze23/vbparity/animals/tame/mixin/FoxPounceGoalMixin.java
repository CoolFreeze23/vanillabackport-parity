package com.coolfreeze23.vbparity.animals.tame.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.animal.Fox;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** PAS-TN-15: native pounce pitch: an upward bias of 6.5 while jumping up, and no update near zero speed. */
@Mixin(targets = "net.minecraft.world.entity.animal.Fox$FoxPounceGoal")
public abstract class FoxPounceGoalMixin {
    @WrapOperation(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/animal/Fox;setXRot(F)V", ordinal = 1))
    private void vbp$nativePitch(Fox fox, float legacy, Operation<Void> original) {
        if (!ParityConfig.NATIVE_FOX_POUNCE.get()) {
            original.call(fox, legacy);
            return;
        }
        Vec3 movement = fox.getDeltaMovement();
        double direction = movement.horizontalDistance();
        float upwardsBias = fox.isJumping() && movement.y > 0.0 ? 6.5F : 1.0F;
        double biasedY = movement.y * upwardsBias;
        double len = Math.sqrt(direction * direction + biasedY * biasedY);
        if (len > 1.0E-5F) {
            original.call(fox, (float) (Math.signum(-biasedY) * Math.acos(direction / len) * (180.0F / (float) Math.PI)));
        }
    }
}
