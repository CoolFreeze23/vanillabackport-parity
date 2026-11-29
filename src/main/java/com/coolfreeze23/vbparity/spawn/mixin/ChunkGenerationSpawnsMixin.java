package com.coolfreeze23.vbparity.spawn.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.core.Holder;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.biome.Biome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * SPAWN-16: native {@code spawnMobsForChunkGeneration} spawns its creature packs only while {@code spawn_mobs}
 * ({@code doMobSpawning}) is on: {@code if (!mobs.isEmpty() && gameRules.get(SPAWN_MOBS))}. Nothing is drawn before
 * that test, so returning at the head is the same as native skipping the body.
 */
@Mixin(NaturalSpawner.class)
public abstract class ChunkGenerationSpawnsMixin {
    @Inject(method = "spawnMobsForChunkGeneration", at = @At("HEAD"), cancellable = true)
    private static void vbp$respectDoMobSpawning(ServerLevelAccessor level, Holder<Biome> biome, ChunkPos chunkPos, RandomSource random, CallbackInfo ci) {
        if (ParityConfig.NATIVE_CHUNK_GENERATION_SPAWNS.get() && !level.getLevel().getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)) {
            ci.cancel();
        }
    }
}
