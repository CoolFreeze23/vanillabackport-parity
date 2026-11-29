package com.coolfreeze23.vbparity.vworld.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.vworld.WorldSwitches;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * WORLD-09: native world spawn search scores a candidate as minFitness * 2048^2 + x^2 + z^2; 1.21.1 adds
 * 1e8 * (r^2 / 2500^2)^2 to the fitness. The sampled points and the radial search are the same.
 */
@Mixin(targets = "net.minecraft.world.level.biome.Climate$SpawnFinder")
public abstract class SpawnFinderMixin {
    @ModifyArg(method = "getSpawnPositionAndFitness", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/biome/Climate$SpawnFinder$Result;<init>(Lnet/minecraft/core/BlockPos;J)V"), index = 1)
    private static long vbp$nativeFitness(long fitness, @Local(ordinal = 1) long minFitness, @Local(argsOnly = true, ordinal = 0) int x,
                                          @Local(argsOnly = true, ordinal = 1) int z) {
        if (!WorldSwitches.on(ParityConfig.NATIVE_SPAWN_SEARCH)) {
            return fitness;
        }
        return minFitness * Mth.square(2048L) + Mth.square((long) x) + Mth.square((long) z);
    }
}
