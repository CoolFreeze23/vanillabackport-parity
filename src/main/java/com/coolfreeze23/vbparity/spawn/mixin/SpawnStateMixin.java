package com.coolfreeze23.vbparity.spawn.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LocalMobCapCalculator;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.PotentialCalculator;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * SPAWN-15: native 26.2 tests the global mob cap once per tick ({@code NaturalSpawner.getFilteredSpawningCategories}
 * → {@code SpawnState.canSpawnForCategoryGlobal}, from the counts {@code createState} made at the start of the tick)
 * and then only the per-player local cap at each chunk ({@code canSpawnForCategoryLocal}). 1.21.1 re-tests the global
 * cap at every chunk against the running count, so it stops mid-tick. The global result is taken when the state is
 * built (before any spawn of this tick) and {@code canSpawnForCategory} uses it with the live local cap.
 */
@Mixin(NaturalSpawner.SpawnState.class)
public abstract class SpawnStateMixin {
    @Shadow
    @Final
    private int spawnableChunkCount;
    @Shadow
    @Final
    private Object2IntOpenHashMap<MobCategory> mobCategoryCounts;
    @Shadow
    @Final
    private LocalMobCapCalculator localMobCapCalculator;

    @Unique
    private boolean[] vbp$globalAtTickStart;

    @Inject(method = "<init>", at = @At("TAIL"))
    private void vbp$snapshotGlobalCap(int spawnableChunkCount, Object2IntOpenHashMap<MobCategory> counts, PotentialCalculator potential,
                                       LocalMobCapCalculator calculator, CallbackInfo ci) {
        MobCategory[] categories = MobCategory.values();
        boolean[] global = new boolean[categories.length];
        for (MobCategory category : categories) {
            int max = category.getMaxInstancesPerChunk() * this.spawnableChunkCount / vbp$magicNumber();
            global[category.ordinal()] = this.mobCategoryCounts.getInt(category) < max;
        }
        this.vbp$globalAtTickStart = global;
    }

    @Inject(method = "canSpawnForCategory", at = @At("HEAD"), cancellable = true)
    private void vbp$globalOncePerTick(MobCategory category, ChunkPos pos, CallbackInfoReturnable<Boolean> cir) {
        if (this.vbp$globalAtTickStart != null && ParityConfig.NATIVE_MOB_CAP.get()) {
            cir.setReturnValue(this.vbp$globalAtTickStart[category.ordinal()] && this.localMobCapCalculator.canSpawn(category, pos));
        }
    }

    /** {@code NaturalSpawner.MAGIC_NUMBER}, (int) 17^2 in both versions. */
    @Unique
    private static int vbp$magicNumber() {
        return (int) Math.pow(17.0, 2.0);
    }
}
