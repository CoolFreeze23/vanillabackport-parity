package com.coolfreeze23.vbparity.vblocks.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.NetherPortalBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * VBLK-F02: native NetherPortalBlock.randomTick. No roll on Peaceful (tested before the roll), the spawn needs a
 * player close enough for spawning (tested after the roll, so the draw still happens), and the piglin's vehicle
 * (chicken jockey) gets a portal cooldown too. The add-on's NetherPortalRuleMixin already ANDs spawn_monsters in.
 */
@Mixin(NetherPortalBlock.class)
public abstract class NetherPortalSpawnMixin {
    @ModifyExpressionValue(method = "randomTick", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/GameRules;getBoolean(Lnet/minecraft/world/level/GameRules$Key;)Z"))
    private boolean vbp$notPeaceful(boolean value, @Local(argsOnly = true) ServerLevel level) {
        return value && (!ParityConfig.NATIVE_RANDOM_TICK_RANGE.get() || level.getDifficulty() != Difficulty.PEACEFUL);
    }

    @ModifyExpressionValue(method = "randomTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/RandomSource;nextInt(I)I"))
    private int vbp$playerClose(int roll, @Local(argsOnly = true) ServerLevel level, @Local(argsOnly = true) BlockPos pos) {
        if (ParityConfig.NATIVE_RANDOM_TICK_RANGE.get() && !vbp$anyPlayerCloseEnoughForSpawning(level, new ChunkPos(pos))) {
            return Integer.MAX_VALUE;
        }
        return roll;
    }

    /**
     * Native ServerLevel/ChunkMap.anyPlayerCloseEnoughForSpawning (ENG-A06): within 5 chunks of a player known to the
     * distance manager (spectators included while they generate chunks) without the per-player test, beyond 8 never,
     * otherwise the per-player test.
     */
    @org.spongepowered.asm.mixin.Unique
    private static boolean vbp$anyPlayerCloseEnoughForSpawning(ServerLevel level, ChunkPos chunk) {
        int distance = com.coolfreeze23.vbparity.engine.SpawnDistance.distance(level.getChunkSource().chunkMap.getDistanceManager(), chunk.toLong());
        if (distance <= com.coolfreeze23.vbparity.engine.SpawnDistance.INSCRIBED_SQUARE_SPAWN_DISTANCE_CHUNK) {
            return true;
        }
        return distance <= 8 && ((ChunkMapInvoker) (Object) level.getChunkSource().chunkMap).vbp$anyPlayerCloseEnoughForSpawning(chunk);
    }

    @Inject(method = "randomTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;setPortalCooldown()V", shift = At.Shift.AFTER))
    private void vbp$vehicleCooldown(CallbackInfo ci, @Local Entity entity) {
        if (ParityConfig.NATIVE_RANDOM_TICK_RANGE.get() && entity.getVehicle() != null) {
            entity.getVehicle().setPortalCooldown();
        }
    }
}
