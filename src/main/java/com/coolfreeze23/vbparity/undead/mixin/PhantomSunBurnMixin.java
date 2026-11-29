package com.coolfreeze23.vbparity.undead.mixin;

import com.coolfreeze23.vbparity.undead.UndeadParity;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.monster.Phantom;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** HOS-C06: the phantom's own 1.21.1 burn (before movement, ignoring a head item) is switched off without drawing. */
@Mixin(Phantom.class)
public abstract class PhantomSunBurnMixin {
    @WrapOperation(method = "aiStep", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/monster/Phantom;isSunBurnTick()Z"))
    private boolean vbp$noLegacyBurn(Phantom self, Operation<Boolean> original) {
        return !UndeadParity.legacyBurnOff(self) && original.call(self);
    }
}
