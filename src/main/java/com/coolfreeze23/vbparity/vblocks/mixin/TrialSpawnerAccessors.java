package com.coolfreeze23.vbparity.vblocks.mixin;

import net.minecraft.world.level.block.entity.trialspawner.TrialSpawner;
import net.minecraft.world.level.block.entity.trialspawner.TrialSpawnerConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(TrialSpawner.class)
public interface TrialSpawnerAccessors {
    @Mutable
    @Accessor("normalConfig")
    void vbp$setNormalConfig(TrialSpawnerConfig config);

    @Mutable
    @Accessor("ominousConfig")
    void vbp$setOminousConfig(TrialSpawnerConfig config);

    @Accessor("ominousConfig")
    TrialSpawnerConfig vbp$ominousConfig();
}
