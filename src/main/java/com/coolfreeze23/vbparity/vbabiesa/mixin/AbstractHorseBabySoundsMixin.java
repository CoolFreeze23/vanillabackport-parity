package com.coolfreeze23.vbparity.vbabiesa.mixin;

import com.coolfreeze23.vbparity.vbabiesa.BabyHorseSounds;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * CL-11: native 26.2 AbstractHorse plays {@code entity.baby_horse.land} and {@code entity.baby_horse.step} for every
 * foal that inherits causeFallDamage / playStepSound (horse, donkey, mule, skeleton and zombie horse; camel for land).
 */
@Mixin(AbstractHorse.class)
public abstract class AbstractHorseBabySoundsMixin {
    @ModifyExpressionValue(method = "causeFallDamage", at = @At(value = "FIELD", target = "Lnet/minecraft/sounds/SoundEvents;HORSE_LAND:Lnet/minecraft/sounds/SoundEvent;"))
    private SoundEvent vbp$babyLand(SoundEvent sound) {
        return BabyHorseSounds.pick((AbstractHorse) (Object) this, sound, BabyHorseSounds.LAND);
    }

    @ModifyExpressionValue(method = "playStepSound", at = @At(value = "FIELD", target = "Lnet/minecraft/sounds/SoundEvents;HORSE_STEP:Lnet/minecraft/sounds/SoundEvent;"))
    private SoundEvent vbp$babyStep(SoundEvent sound) {
        return BabyHorseSounds.pick((AbstractHorse) (Object) this, sound, BabyHorseSounds.STEP);
    }
}
