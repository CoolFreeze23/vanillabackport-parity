package com.coolfreeze23.vbparity.vbabiesa.mixin;

import com.coolfreeze23.vbparity.vbabiesa.BabyHorseSounds;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.animal.horse.Horse;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** CL-11: native 26.2 Horse plays the {@code entity.baby_horse.*} sounds while it is a foal (horses only). */
@Mixin(Horse.class)
public abstract class HorseBabySoundsMixin {
    @ModifyReturnValue(method = "getAmbientSound", at = @At("RETURN"))
    private SoundEvent vbp$babyAmbient(SoundEvent sound) {
        return BabyHorseSounds.pick((Horse) (Object) this, sound, BabyHorseSounds.AMBIENT);
    }

    @ModifyReturnValue(method = "getDeathSound", at = @At("RETURN"))
    private SoundEvent vbp$babyDeath(SoundEvent sound) {
        return BabyHorseSounds.pick((Horse) (Object) this, sound, BabyHorseSounds.DEATH);
    }

    @ModifyReturnValue(method = "getEatingSound", at = @At("RETURN"))
    private SoundEvent vbp$babyEat(SoundEvent sound) {
        return BabyHorseSounds.pick((Horse) (Object) this, sound, BabyHorseSounds.EAT);
    }

    @ModifyReturnValue(method = "getHurtSound", at = @At("RETURN"))
    private SoundEvent vbp$babyHurt(SoundEvent sound) {
        return BabyHorseSounds.pick((Horse) (Object) this, sound, BabyHorseSounds.HURT);
    }

    @ModifyReturnValue(method = "getAngrySound", at = @At("RETURN"))
    private SoundEvent vbp$babyAngry(SoundEvent sound) {
        return BabyHorseSounds.pick((Horse) (Object) this, sound, BabyHorseSounds.ANGRY);
    }

    @ModifyExpressionValue(method = "playGallopSound", at = @At(value = "FIELD", target = "Lnet/minecraft/sounds/SoundEvents;HORSE_BREATHE:Lnet/minecraft/sounds/SoundEvent;"))
    private SoundEvent vbp$babyBreathe(SoundEvent sound) {
        return BabyHorseSounds.pick((Horse) (Object) this, sound, BabyHorseSounds.BREATHE);
    }
}
