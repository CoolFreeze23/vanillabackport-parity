package com.coolfreeze23.vbparity.vblocks.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.world.level.block.entity.trialspawner.TrialSpawnerData;
import net.minecraft.world.level.block.entity.trialspawner.TrialSpawnerState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Trace E-NEW-6: native TrialSpawnerState (WAITING_FOR_PLAYERS and ACTIVE with spawning off) only resets the
 * statistics (players, mob count, next spawn, cooldown) and keeps the tracked mobs and the queued mob; the full reset
 * stays at the end of COOLDOWN.
 */
@Mixin(TrialSpawnerState.class)
public abstract class TrialSpawnerResetMixin {
    @Redirect(method = "tickAndGetNext", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/block/entity/trialspawner/TrialSpawnerData;reset()V", ordinal = 0))
    private void vbp$statisticsOnlyWaiting(TrialSpawnerData data) {
        vbp$reset(data);
    }

    @Redirect(method = "tickAndGetNext", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/block/entity/trialspawner/TrialSpawnerData;reset()V", ordinal = 1))
    private void vbp$statisticsOnlyActive(TrialSpawnerData data) {
        vbp$reset(data);
    }

    @org.spongepowered.asm.mixin.Unique
    private static void vbp$reset(TrialSpawnerData data) {
        if (!ParityConfig.NATIVE_TRIAL_SPAWNER.get()) {
            data.reset();
            return;
        }
        TrialSpawnerDataAccessor access = (TrialSpawnerDataAccessor) (Object) data;
        access.vbp$detectedPlayers().clear();
        access.vbp$setTotalMobsSpawned(0);
        access.vbp$setNextMobSpawnsAt(0L);
        access.vbp$setCooldownEndsAt(0L);
    }
}
