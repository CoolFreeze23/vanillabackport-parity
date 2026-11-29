package com.coolfreeze23.vbparity.undead.mixin;

import com.blackgear.vanillabackport.common.level.entities.mob.animal.nautilus.ZombieNautilus;
import com.coolfreeze23.vbparity.undead.UndeadParity;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * HOS-Z13 (VB side): VB burns the zombie nautilus after its whole aiStep. While native burning is on it burns in
 * Mob.aiStep through the tag instead (MobNativeBurnMixin, BODY slot), so VB's late roll is skipped without drawing.
 */
@Mixin(ZombieNautilus.class)
public abstract class ZombieNautilusSunBurnMixin {
    @WrapOperation(method = "aiStep", at = @At(value = "INVOKE", target = "isSunBurnTick()Z"))
    private boolean vbp$noLegacyBurn(ZombieNautilus self, Operation<Boolean> original) {
        return !UndeadParity.legacyBurnOff(self) && original.call(self);
    }
}
