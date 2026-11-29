package com.coolfreeze23.vbparity.undead.mixin;

import com.coolfreeze23.vbparity.undead.UndeadParity;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** HOS-Z13: the skeleton family's own 1.21.1 burn (before movement, no alive check) is switched off without drawing. */
@Mixin(AbstractSkeleton.class)
public abstract class AbstractSkeletonSunBurnMixin {
    @WrapOperation(method = "aiStep", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/monster/AbstractSkeleton;isSunBurnTick()Z"))
    private boolean vbp$noLegacyBurn(AbstractSkeleton self, Operation<Boolean> original) {
        return !UndeadParity.legacyBurnOff(self) && original.call(self);
    }
}
