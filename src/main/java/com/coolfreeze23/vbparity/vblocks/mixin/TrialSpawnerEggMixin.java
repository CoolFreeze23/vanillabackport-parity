package com.coolfreeze23.vbparity.vblocks.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import java.util.Optional;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.util.random.SimpleWeightedRandomList;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.SpawnData;
import net.minecraft.world.level.block.entity.TrialSpawnerBlockEntity;
import net.minecraft.world.level.block.entity.trialspawner.TrialSpawner;
import net.minecraft.world.level.block.entity.trialspawner.TrialSpawnerConfig;
import net.minecraft.world.level.block.entity.trialspawner.TrialSpawnerState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Trace E-NEW-5: native TrialSpawnerBlockEntity.setEntityId -> TrialSpawner.overrideEntityToSpawn: the data is reset,
 * the normal and ominous configs get spawn_potentials of only that entity (TrialSpawnerConfig.withSpawning), and the
 * spawner goes back to INACTIVE. 1.21.1 only retypes the next mob.
 */
@Mixin(TrialSpawnerBlockEntity.class)
public abstract class TrialSpawnerEggMixin {
    @Shadow
    private TrialSpawner trialSpawner;

    @Inject(method = "setEntityId", at = @At("HEAD"), cancellable = true)
    private void vbp$overrideEntity(EntityType<?> type, RandomSource random, CallbackInfo ci) {
        TrialSpawnerBlockEntity self = (TrialSpawnerBlockEntity) (Object) this;
        if (!ParityConfig.NATIVE_TRIAL_SPAWNER.get() || self.getLevel() == null) {
            return;
        }
        ci.cancel();
        TrialSpawner spawner = this.trialSpawner;
        spawner.getData().reset();
        TrialSpawnerAccessors access = (TrialSpawnerAccessors) (Object) spawner;
        access.vbp$setNormalConfig(vbp$withSpawning(spawner.getNormalConfig(), type));
        access.vbp$setOminousConfig(vbp$withSpawning(access.vbp$ominousConfig(), type));
        spawner.setState(self.getLevel(), TrialSpawnerState.INACTIVE);
        self.setChanged();
    }

    /** Native TrialSpawnerConfig.withSpawning. */
    @org.spongepowered.asm.mixin.Unique
    private static TrialSpawnerConfig vbp$withSpawning(TrialSpawnerConfig config, EntityType<?> type) {
        CompoundTag tag = new CompoundTag();
        tag.putString("id", BuiltInRegistries.ENTITY_TYPE.getKey(type).toString());
        SpawnData spawnData = new SpawnData(tag, Optional.empty(), Optional.empty());
        return new TrialSpawnerConfig(config.spawnRange(), config.totalMobs(), config.simultaneousMobs(), config.totalMobsAddedPerPlayer(),
            config.simultaneousMobsAddedPerPlayer(), config.ticksBetweenSpawn(), SimpleWeightedRandomList.single(spawnData),
            config.lootTablesToEject(), config.itemsToDropWhenOminous());
    }
}
