package com.coolfreeze23.vbparity.systems.core;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.jetbrains.annotations.Nullable;

/**
 * SYS-16/17: the 1.21.1 game rule ids and their current-game ids, from the current game's GameRuleRegistryFix rename map,
 * with the two inverted rules and the current game's integer bounds.
 */
public final class GameRuleIds {
    /** A 1.21.1 rule and its current-game id. {@code inverted}: the native rule means the opposite. */
    public record Rename(String legacy, String nativeId, boolean inverted, int min, int max) {
        public boolean hasBounds() {
            return min != Integer.MIN_VALUE || max != Integer.MAX_VALUE;
        }
    }

    private static final int NO_MIN = Integer.MIN_VALUE;
    private static final int NO_MAX = Integer.MAX_VALUE;
    public static final List<Rename> RENAMES = List.of(
        r("announceAdvancements", "show_advancement_messages"),
        r("blockExplosionDropDecay", "block_explosion_drop_decay"),
        r("commandBlockOutput", "command_block_output"),
        b("commandModificationBlockLimit", "max_block_modifications", 1, NO_MAX),
        new Rename("disableElytraMovementCheck", "elytra_movement_check", true, NO_MIN, NO_MAX),
        new Rename("disableRaids", "raids", true, NO_MIN, NO_MAX),
        r("doDaylightCycle", "advance_time"),
        r("doEntityDrops", "entity_drops"),
        r("doImmediateRespawn", "immediate_respawn"),
        r("doInsomnia", "spawn_phantoms"),
        r("doLimitedCrafting", "limited_crafting"),
        r("doMobLoot", "mob_drops"),
        r("doMobSpawning", "spawn_mobs"),
        r("doPatrolSpawning", "spawn_patrols"),
        r("doTileDrops", "block_drops"),
        r("doTraderSpawning", "spawn_wandering_traders"),
        r("doVinesSpread", "spread_vines"),
        r("doWardenSpawning", "spawn_wardens"),
        r("doWeatherCycle", "advance_weather"),
        r("drowningDamage", "drowning_damage"),
        r("enderPearlsVanishOnDeath", "ender_pearls_vanish_on_death"),
        r("fallDamage", "fall_damage"),
        r("fireDamage", "fire_damage"),
        r("forgiveDeadPlayers", "forgive_dead_players"),
        r("freezeDamage", "freeze_damage"),
        r("globalSoundEvents", "global_sound_events"),
        r("keepInventory", "keep_inventory"),
        r("lavaSourceConversion", "lava_source_conversion"),
        r("locatorBar", "locator_bar"),
        r("logAdminCommands", "log_admin_commands"),
        b("maxCommandChainLength", "max_command_sequence_length", 0, NO_MAX),
        b("maxCommandForkCount", "max_command_forks", 0, NO_MAX),
        b("maxEntityCramming", "max_entity_cramming", 0, NO_MAX),
        r("mobExplosionDropDecay", "mob_explosion_drop_decay"),
        r("mobGriefing", "mob_griefing"),
        r("naturalRegeneration", "natural_health_regeneration"),
        b("playersNetherPortalCreativeDelay", "players_nether_portal_creative_delay", 0, NO_MAX),
        b("playersNetherPortalDefaultDelay", "players_nether_portal_default_delay", 0, NO_MAX),
        b("playersSleepingPercentage", "players_sleeping_percentage", 0, NO_MAX),
        r("projectilesCanBreakBlocks", "projectiles_can_break_blocks"),
        b("randomTickSpeed", "random_tick_speed", 0, NO_MAX),
        r("reducedDebugInfo", "reduced_debug_info"),
        r("sendCommandFeedback", "send_command_feedback"),
        r("showDeathMessages", "show_death_messages"),
        b("snowAccumulationHeight", "max_snow_accumulation_height", 0, 8),
        b("spawnRadius", "respawn_radius", 0, NO_MAX),
        r("spectatorsGenerateChunks", "spectators_generate_chunks"),
        r("tntExplosionDropDecay", "tnt_explosion_drop_decay"),
        r("universalAnger", "universal_anger"),
        r("waterSourceConversion", "water_source_conversion"),
        // Rules that 1.21.4+ snapshots or other mods may have registered under their camelCase names.
        r("spawnMonsters", "spawn_monsters"),
        r("tntExplodes", "tnt_explodes"),
        r("allowEnteringNetherUsingPortals", "allow_entering_nether_using_portals"),
        r("commandBlocksEnabled", "command_blocks_work"),
        r("spawnerBlocksEnabled", "spawner_blocks_work")
    );

    /** Every game rule id of the current game (26.2), for the {@code minecraft:}-qualified command literals. */
    public static final Set<String> NATIVE_IDS = Set.of(
        "advance_time", "advance_weather", "allow_entering_nether_using_portals", "block_drops", "block_explosion_drop_decay",
        "command_blocks_work", "command_block_output", "drowning_damage", "elytra_movement_check", "ender_pearls_vanish_on_death",
        "entity_drops", "fall_damage", "fire_damage", "fire_spread_radius_around_player", "forgive_dead_players", "freeze_damage",
        "global_sound_events", "immediate_respawn", "keep_inventory", "lava_source_conversion", "limited_crafting", "locator_bar",
        "log_admin_commands", "max_block_modifications", "max_command_forks", "max_command_sequence_length", "max_entity_cramming",
        "max_minecart_speed", "max_snow_accumulation_height", "mob_drops", "mob_explosion_drop_decay", "mob_griefing",
        "natural_health_regeneration", "player_movement_check", "players_nether_portal_creative_delay",
        "players_nether_portal_default_delay", "players_sleeping_percentage", "projectiles_can_break_blocks", "pvp", "raids",
        "random_tick_speed", "reduced_debug_info", "respawn_radius", "send_command_feedback", "show_advancement_messages",
        "show_death_messages", "spawner_blocks_work", "spawn_mobs", "spawn_monsters", "spawn_patrols", "spawn_phantoms",
        "spawn_wandering_traders", "spawn_wardens", "spectators_generate_chunks", "spread_vines", "tnt_explodes",
        "tnt_explosion_drop_decay", "universal_anger", "water_source_conversion"
    );

    private static final Map<String, Rename> BY_LEGACY = new HashMap<>();
    private static final Map<String, Rename> BY_NATIVE = new HashMap<>();

    static {
        for (Rename rename : RENAMES) {
            BY_LEGACY.put(rename.legacy(), rename);
            BY_NATIVE.putIfAbsent(rename.nativeId(), rename);
        }
    }

    private GameRuleIds() {
    }

    private static Rename r(String legacy, String nativeId) {
        return new Rename(legacy, nativeId, false, NO_MIN, NO_MAX);
    }

    private static Rename b(String legacy, String nativeId, int min, int max) {
        return new Rename(legacy, nativeId, false, min, max);
    }

    @Nullable
    public static Rename byLegacy(String legacy) {
        return BY_LEGACY.get(legacy);
    }

    @Nullable
    public static Rename byNative(String nativeId) {
        return BY_NATIVE.get(nativeId);
    }
}
