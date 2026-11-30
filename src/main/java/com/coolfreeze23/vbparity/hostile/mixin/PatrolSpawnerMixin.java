package com.coolfreeze23.vbparity.hostile.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.PatrolSpawner;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * HOS-I10: in the current game the "no patrols in the first five days" rule is part of the
 * {@code can_pillager_patrol_spawn} environment attribute, read where 1.21.1 tests {@code #without_patrol_spawns}
 * (after the 1-in-5 roll, the player pick and the two offsets). 1.21.1 returns before any draw instead. Outcomes are
 * the same; the random calls during days 0-4 now match.
 */
@Mixin(PatrolSpawner.class)
public abstract class PatrolSpawnerMixin {
    @ModifyExpressionValue(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;getDayTime()J"))
    private long vbp$noEarlyReturn(long dayTime) {
        return ParityConfig.NATIVE_PATROL_SPAWNER.get() ? Long.MAX_VALUE : dayTime;
    }

    @ModifyExpressionValue(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/Holder;is(Lnet/minecraft/tags/TagKey;)Z"))
    private boolean vbp$earlyGameWithBiome(boolean withoutPatrols, @Local(argsOnly = true) ServerLevel level,
                                           @Local net.minecraft.core.BlockPos.MutableBlockPos spawnPos) {
        com.coolfreeze23.vbparity.sweep.env.EnvSystem env = ParityConfig.NATIVE_PATROL_SPAWNER.get()
                ? com.coolfreeze23.vbparity.sweep.env.EnvRuntime.system(level) : null;
        if (env != null) {
            // Native: gameplay/can_pillager_patrol_spawn at the spawn position (biome, then early_game timeline AND).
            return !env.getValue(com.coolfreeze23.vbparity.sweep.env.EnvAttributes.CAN_PILLAGER_PATROL_SPAWN, spawnPos);
        }
        return withoutPatrols || ParityConfig.NATIVE_PATROL_SPAWNER.get() && level.getDayTime() / 24000L < 5L;
    }
}
