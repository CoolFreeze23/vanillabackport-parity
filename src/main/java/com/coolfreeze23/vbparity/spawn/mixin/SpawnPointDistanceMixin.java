package com.coolfreeze23.vbparity.spawn.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Position;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.NaturalSpawner;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * tech-spawning N5: native keeps natural spawns 24 blocks away from the respawn point only in the respawn point's
 * dimension ({@code respawnData.dimension() == level.dimension()}). The 1.21.1 world spawn always belongs to the
 * overworld, but its coordinates were applied in every dimension.
 */
@Mixin(NaturalSpawner.class)
public abstract class SpawnPointDistanceMixin {
    @WrapOperation(method = "isRightDistanceToPlayerAndSpawnPoint",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/core/BlockPos;closerToCenterThan(Lnet/minecraft/core/Position;D)Z"))
    private static boolean vbp$spawnPointDimension(BlockPos spawn, Position pos, double distance, Operation<Boolean> original,
                                                   @Local(argsOnly = true) ServerLevel level) {
        if (ParityConfig.NATIVE_SPAWN_DETAILS.get() && level.dimension() != Level.OVERWORLD) {
            return false;
        }
        return original.call(spawn, pos, distance);
    }
}
