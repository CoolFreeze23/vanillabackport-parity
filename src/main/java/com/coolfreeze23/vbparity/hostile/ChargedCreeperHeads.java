package com.coolfreeze23.vbparity.hostile;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

/**
 * HOS-C13: the current game drops a charged creeper's victim head from {@code minecraft:charged_creeper/root}, rolled
 * with the victim as {@code this} when the creeper is credited with the kill ({@code Creeper.killedEntity}), before
 * the victim's own loot, and at most once per creeper.
 */
public final class ChargedCreeperHeads {
    public static final ResourceKey<LootTable> CHARGED_CREEPER =
        ResourceKey.create(Registries.LOOT_TABLE, ResourceLocation.withDefaultNamespace("charged_creeper/root"));

    /** The damage source of the death in progress ({@code LivingEntity.die}); 1.21.1's killedEntity doesn't get it. */
    public static DamageSource dyingSource;

    private ChargedCreeperHeads() {
    }

    /** Native {@code dropFromLootTable(level, source, false, CHARGED_CREEPER, consumer)} on the victim; true if an item dropped. */
    public static boolean drop(ServerLevel level, LivingEntity victim, DamageSource source) {
        LootTable table = level.getServer().reloadableRegistries().getLootTable(CHARGED_CREEPER);
        LootParams params = new LootParams.Builder(level)
            .withParameter(LootContextParams.THIS_ENTITY, victim)
            .withParameter(LootContextParams.ORIGIN, victim.position())
            .withParameter(LootContextParams.DAMAGE_SOURCE, source)
            .withOptionalParameter(LootContextParams.ATTACKING_ENTITY, source.getEntity())
            .withOptionalParameter(LootContextParams.DIRECT_ATTACKING_ENTITY, source.getDirectEntity())
            .create(LootContextParamSets.ENTITY);
        boolean[] dropped = {false};
        table.getRandomItems(params, victim.getLootTableSeed(), stack -> {
            victim.spawnAtLocation(stack);
            dropped[0] = true;
        });
        return dropped[0];
    }

    /** Native {@code Creeper.shouldDropLoot(level)}: not a baby and {@code doMobLoot}. */
    public static boolean creeperDropsLoot(ServerLevel level, LivingEntity creeper) {
        return !creeper.isBaby() && level.getGameRules().getBoolean(GameRules.RULE_DOMOBLOOT);
    }
}
