package com.coolfreeze23.vbparity.undead.mixin;

import com.coolfreeze23.vbparity.undead.UndeadParity;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.monster.Zombie;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * HOS-Z13 / HOS-Z10: the zombie family's own 1.21.1 burn (before movement, also for zombified piglins) is switched
 * off without drawing. Native burns zombies, zombie villagers and drowned through Mob.aiStep and the tag
 * (MobNativeBurnMixin), and zombified piglins not at all.
 */
@Mixin(Zombie.class)
public abstract class ZombieSunBurnMixin {
    @WrapOperation(method = "aiStep", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/monster/Zombie;isSunSensitive()Z"))
    private boolean vbp$noLegacyBurn(Zombie self, Operation<Boolean> original) {
        return !UndeadParity.legacyBurnOff(self) && original.call(self);
    }
}
