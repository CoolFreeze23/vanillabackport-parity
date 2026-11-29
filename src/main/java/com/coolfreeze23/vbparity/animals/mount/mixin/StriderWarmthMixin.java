package com.coolfreeze23.vbparity.animals.mount.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.entity.monster.Strider;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** PAS-BE-09: native striders are warm in warm blocks or while riding a warm strider. */
@Mixin(Strider.class)
public abstract class StriderWarmthMixin {
    @WrapOperation(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/monster/Strider;setSuffocating(Z)V"))
    private void vbp$warmOnWarmStrider(Strider self, boolean suffocating, Operation<Void> original, @Local(ordinal = 0) boolean inWarmBlocks) {
        if (ParityConfig.NATIVE_STRIDER_WARMTH.get()) {
            boolean onWarmStrider = self.getVehicle() instanceof Strider strider && !strider.isSuffocating();
            suffocating = !inWarmBlocks && !onWarmStrider;
        }
        original.call(self, suffocating);
    }
}
