package com.coolfreeze23.vbparity.etrade.mixin;

import com.coolfreeze23.vbparity.etrade.golden.AgeLock;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.animal.horse.Llama;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Native AbstractHorse/Llama.handleEating: {@code isBaby() && ageUp > 0 && !isAgeLocked()}. */
@Mixin({AbstractHorse.class, Llama.class})
public abstract class HorseAgeLockMixin {
    @ModifyExpressionValue(method = "handleEating", require = 1, at = @At(value = "INVOKE", target = "isBaby()Z"))
    private boolean vbp$notAgeLocked(boolean isBaby) {
        return isBaby && !(AgeLock.on() && AgeLock.isAgeLocked((AbstractHorse) (Object) this));
    }
}
