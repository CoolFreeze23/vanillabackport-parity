package com.coolfreeze23.vbparity.spawn.mixin;

import com.blackgear.vanillabackport.common.level.block_entities.CreakingHeartBlockEntity;
import com.coolfreeze23.vbparity.spawn.SpawnMonstersRule;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.level.GameRules;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** AI-CRK-D2: native hearts spawn a creaking only while {@code isSpawningMonsters()} ({@code spawn_mobs && spawn_monsters}). */
@Mixin(CreakingHeartBlockEntity.class)
public abstract class CreakingHeartSpawnMonstersMixin {
    @WrapOperation(
        method = "serverTick",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/GameRules;getBoolean(Lnet/minecraft/world/level/GameRules$Key;)Z")
    )
    private static boolean vbp$spawnMonsters(GameRules rules, GameRules.Key<GameRules.BooleanValue> key, Operation<Boolean> original) {
        boolean value = original.call(rules, key);
        return key == GameRules.RULE_DOMOBSPAWNING ? value && SpawnMonstersRule.spawnMonsters(rules) : value;
    }
}
