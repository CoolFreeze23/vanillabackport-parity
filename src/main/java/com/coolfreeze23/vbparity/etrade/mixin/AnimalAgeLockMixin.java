package com.coolfreeze23.vbparity.etrade.mixin;

import com.coolfreeze23.vbparity.etrade.golden.AgeLock;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.animal.Animal;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Native Animal.mobInteract feeds a baby only {@code if (this.canAgeUp())} (1.21.1: {@code isBaby()}). */
@Mixin(Animal.class)
public abstract class AnimalAgeLockMixin {
    @ModifyExpressionValue(method = "mobInteract", require = 1, at = @At(value = "INVOKE", target = "isBaby()Z"))
    private boolean vbp$canAgeUp(boolean isBaby) {
        return AgeLock.on() ? AgeLock.canAgeUp((AgeableMob) (Object) this) : isBaby;
    }
}
