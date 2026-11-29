package com.coolfreeze23.vbparity.hostile.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.entity.monster.Witch;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** HOS-C05: native witches throw at 0.45 instead of 0.75 when the target is at most 2 blocks away horizontally. */
@Mixin(Witch.class)
public abstract class WitchThrowMixin {
    @ModifyArg(method = "performRangedAttack", index = 3, at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/projectile/ThrownPotion;shoot(DDDFF)V"))
    private float vbp$closeThrowSpeed(float velocity, @Local(ordinal = 3) double distance) {
        return distance <= 2.0 && ParityConfig.NATIVE_WITCH_THROW.get() ? 0.45F : velocity;
    }
}
