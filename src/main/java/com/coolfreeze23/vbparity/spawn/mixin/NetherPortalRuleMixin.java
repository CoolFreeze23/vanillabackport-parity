package com.coolfreeze23.vbparity.spawn.mixin;

import com.coolfreeze23.vbparity.spawn.SpawnMonstersRule;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.level.block.NetherPortalBlock;
import net.minecraft.world.level.GameRules;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Native {@code ServerLevel.isSpawningMonsters()} ({@code spawn_mobs && spawn_monsters}) replaces 1.21.1's plain
 * {@code doMobSpawning} test in {@code NetherPortalBlock.randomTick}. The rule is ANDed into the {@code doMobSpawning} read, so the random
 * draws around it keep their 1.21.1 (= native) order.
 */
@Mixin(NetherPortalBlock.class)
public abstract class NetherPortalRuleMixin {
    @WrapOperation(
        method = "randomTick",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/GameRules;getBoolean(Lnet/minecraft/world/level/GameRules$Key;)Z")
    )
    private boolean vbp$spawnMonsters(GameRules rules, GameRules.Key<GameRules.BooleanValue> key, Operation<Boolean> original) {
        boolean value = original.call(rules, key);
        return key == GameRules.RULE_DOMOBSPAWNING ? value && SpawnMonstersRule.spawnMonsters(rules) : value;
    }
}
