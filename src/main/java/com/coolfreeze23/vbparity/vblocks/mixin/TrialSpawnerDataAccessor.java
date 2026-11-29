package com.coolfreeze23.vbparity.vblocks.mixin;

import java.util.Set;
import java.util.UUID;
import net.minecraft.world.level.block.entity.trialspawner.TrialSpawnerData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(TrialSpawnerData.class)
public interface TrialSpawnerDataAccessor {
    @Accessor("detectedPlayers")
    Set<UUID> vbp$detectedPlayers();

    @Accessor("totalMobsSpawned")
    void vbp$setTotalMobsSpawned(int value);

    @Accessor("nextMobSpawnsAt")
    void vbp$setNextMobSpawnsAt(long value);

    @Accessor("cooldownEndsAt")
    void vbp$setCooldownEndsAt(long value);
}
