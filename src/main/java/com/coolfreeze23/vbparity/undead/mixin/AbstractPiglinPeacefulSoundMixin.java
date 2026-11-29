package com.coolfreeze23.vbparity.undead.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.monster.piglin.AbstractPiglin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * HOS-P12: native AbstractPiglin.customServerAiStep plays the zombification sound only off Peaceful. With the add-on's
 * Peaceful piglins (MISC-31) the zombified piglin can't be created on Peaceful, so the 300-tick timer stays over the
 * limit and 1.21.1 played piglin.converted_to_zombified every tick. Only reachable through MISC-31, so not switched.
 */
@Mixin(AbstractPiglin.class)
public abstract class AbstractPiglinPeacefulSoundMixin {
    @WrapWithCondition(method = "customServerAiStep", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/monster/piglin/AbstractPiglin;playConvertedSound()V"))
    private boolean vbp$silentOnPeaceful(AbstractPiglin self) {
        return self.level().getDifficulty() != Difficulty.PEACEFUL;
    }
}
