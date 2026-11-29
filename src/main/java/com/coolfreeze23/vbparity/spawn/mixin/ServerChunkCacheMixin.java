package com.coolfreeze23.vbparity.spawn.mixin;

import com.coolfreeze23.vbparity.spawn.SpawnMonstersRule;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/**
 * AI-CRK-D2 / native gamerules: native {@code setSpawnSettings(level.isSpawningMonsters())} makes the hostile flag
 * {@code spawn_mobs && spawn_monsters}. Every read of {@code spawnEnemies} in the tick (natural monster spawning and
 * the hostile custom spawners: patrols, phantoms, village sieges) also needs {@code spawn_monsters}.
 */
@Mixin(ServerChunkCache.class)
public abstract class ServerChunkCacheMixin {
    @Shadow
    @Final
    public ServerLevel level;

    @ModifyExpressionValue(method = "tickChunks", at = @At(value = "FIELD", target = "Lnet/minecraft/server/level/ServerChunkCache;spawnEnemies:Z"))
    private boolean vbp$spawnMonstersRule(boolean spawnEnemies) {
        return spawnEnemies && SpawnMonstersRule.spawnMonsters(this.level);
    }
}
