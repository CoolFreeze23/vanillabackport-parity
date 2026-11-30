package com.coolfreeze23.vbparity.engine.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalBooleanRef;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.DistanceManager;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/**
 * ENG-A05: the current game has no spawn-animals property; friendly natural spawns and the cat spawner always run
 * (native {@code setSpawnSettings(spawnEnemies)}). Gated by native_server_properties.
 * <p>
 * ENG-A07: native {@code collectSpawningChunks} + {@code tickSpawningChunk}: every chunk within spawning distance of a player
 * gains inhabited time; only natural spawning needs the chunk to be entity-ticking ({@code canSpawnEntitiesInChunk}); and
 * the level random shuffles only those spawning chunks.
 */
@Mixin(ServerChunkCache.class)
public abstract class ServerChunkCacheEngineMixin {
    @Shadow
    @Final
    public ServerLevel level;
    @Shadow
    @Final
    public ChunkMap chunkMap;
    @Shadow
    @Final
    private DistanceManager distanceManager;
    @org.spongepowered.asm.mixin.Unique
    private final List<Object> vbp$spawning = new ArrayList<>();
    @org.spongepowered.asm.mixin.Unique
    private final List<Object> vbp$rest = new ArrayList<>();

    @ModifyExpressionValue(method = "tickChunks", at = @At(value = "FIELD", target = "Lnet/minecraft/server/level/ServerChunkCache;spawnFriendlies:Z"))
    private boolean vbp$noSpawnAnimalsProperty(boolean spawnFriendlies) {
        return spawnFriendlies || ParityConfig.on(ParityConfig.NATIVE_SERVER_PROPERTIES);
    }

    @WrapOperation(method = "tickChunks", at = @At(value = "INVOKE", target = "Lnet/minecraft/Util;shuffle(Ljava/util/List;Lnet/minecraft/util/RandomSource;)V"))
    private void vbp$shuffleSpawningChunks(List<?> list, RandomSource random, Operation<Void> original) {
        if (!ParityConfig.on(ParityConfig.NATIVE_SPAWNING_CHUNKS)) {
            original.call(list, random);
            return;
        }
        @SuppressWarnings("unchecked")
        List<Object> all = (List<Object>) list;
        List<Object> spawning = this.vbp$spawning;
        List<Object> rest = this.vbp$rest;
        spawning.clear();
        rest.clear();
        for (Object entry : all) {
            ChunkPos pos = ((ChunkAndHolderAccessor) entry).vbp$chunk().getPos();
            if (((com.coolfreeze23.vbparity.vblocks.mixin.ChunkMapInvoker) (Object) this.chunkMap).vbp$anyPlayerCloseEnoughForSpawning(pos) || this.distanceManager.shouldForceTicks(pos.toLong())) {
                spawning.add(entry);
            } else {
                rest.add(entry);
            }
        }
        original.call(spawning, random);
        all.clear();
        all.addAll(spawning);
        // The rest do nothing in the loop; they stay in the list for the broadcast pass.
        all.addAll(rest);
        spawning.clear();
        rest.clear();
    }

    @ModifyExpressionValue(method = "tickChunks", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/level/ServerLevel;isNaturalSpawningAllowed(Lnet/minecraft/world/level/ChunkPos;)Z"))
    private boolean vbp$inhabitedWithoutEntityTicking(boolean allowed, @Share("vbp$entityTicking") LocalBooleanRef entityTicking) {
        entityTicking.set(allowed);
        return allowed || ParityConfig.on(ParityConfig.NATIVE_SPAWNING_CHUNKS);
    }

    @WrapWithCondition(method = "tickChunks", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/NaturalSpawner;spawnForChunk(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/level/chunk/LevelChunk;Lnet/minecraft/world/level/NaturalSpawner$SpawnState;ZZZ)V"))
    private boolean vbp$spawnOnlyWhenEntityTicking(ServerLevel level, LevelChunk chunk, NaturalSpawner.SpawnState state, boolean friendlies,
                                                   boolean enemies, boolean persistent, @Share("vbp$entityTicking") LocalBooleanRef entityTicking) {
        return entityTicking.get() || !ParityConfig.on(ParityConfig.NATIVE_SPAWNING_CHUNKS) || this.distanceManager.shouldForceTicks(chunk.getPos().toLong());
    }

    /** With native_random_tick_range off the 1.21.1 in-loop random tick keeps its old chunk set. */
    @WrapWithCondition(method = "tickChunks", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/level/ServerLevel;tickChunk(Lnet/minecraft/world/level/chunk/LevelChunk;I)V"))
    private boolean vbp$randomTickKeepsOldSet(ServerLevel level, LevelChunk chunk, int speed, @Share("vbp$entityTicking") LocalBooleanRef entityTicking) {
        return entityTicking.get() || !ParityConfig.on(ParityConfig.NATIVE_SPAWNING_CHUNKS) || this.distanceManager.shouldForceTicks(chunk.getPos().toLong());
    }
}
