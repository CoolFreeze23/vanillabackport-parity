package com.coolfreeze23.vbparity.animals.ground.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.animal.axolotl.Axolotl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** PAS-GW-16 (b): the play-dead roll draws from the axolotl's own random, as native does. */
@Mixin(Axolotl.class)
public abstract class AxolotlRandomMixin {
    @ModifyExpressionValue(method = "hurt", at = @At(value = "FIELD", target = "Lnet/minecraft/world/level/Level;random:Lnet/minecraft/util/RandomSource;"))
    private RandomSource vbp$ownRandom(RandomSource levelRandom) {
        return ParityConfig.NATIVE_MOB_RNG_SOURCES.get() ? ((Axolotl) (Object) this).getRandom() : levelRandom;
    }
}
