package com.coolfreeze23.vbparity.spawn.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** tech-spawning N4: native {@code Mob.checkMobSpawnRules} skips the block-below test for {@code EntitySpawnReason.isSpawner} (spawner and trial spawner). */
@Mixin(Mob.class)
public abstract class MobTrialSpawnerRuleMixin {
    @ModifyReturnValue(method = "checkMobSpawnRules", at = @At("RETURN"))
    private static boolean vbp$trialSpawnerIsSpawner(boolean valid, @Local(argsOnly = true) MobSpawnType reason) {
        return valid || (reason == MobSpawnType.TRIAL_SPAWNER && ParityConfig.NATIVE_SPAWN_DETAILS.get());
    }
}
