package com.coolfreeze23.vbparity.rng;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.tree.CommandNode;
import java.util.Map;
import net.minecraft.commands.CommandSourceStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/**
 * native_gamerule_ids (p2-misc residue, locatorBar): 26.2 turned every gamerule into a registry entry with a snake_case
 * id ({@code /gamerule locator_bar}, {@code keep_inventory}, {@code advance_time}...). Its own datafixer
 * (GameRuleRegistryFix) maps the old keys; this table is that fixer minus the three inverted booleans
 * (disableRaids/raids, disableElytraMovementCheck, disablePlayerMovementCheck) and the merged fire-tick rules.
 * Each native id is added under /gamerule as an alias of the 1.21.1 rule (same query and set commands), so native
 * commands and functions work. The saved key stays the 1.21.1 one, so worlds load both ways.
 */
@EventBusSubscriber(modid = "vbparity")
public final class NativeGameRuleIds {
    public static final Map<String, String> NATIVE_IDS = Map.ofEntries(
        Map.entry("allowEnteringNetherUsingPortals", "allow_entering_nether_using_portals"),
        Map.entry("announceAdvancements", "show_advancement_messages"),
        Map.entry("blockExplosionDropDecay", "block_explosion_drop_decay"),
        Map.entry("commandBlockOutput", "command_block_output"),
        Map.entry("enableCommandBlocks", "command_blocks_work"),
        Map.entry("commandBlocksEnabled", "command_blocks_work"),
        Map.entry("commandModificationBlockLimit", "max_block_modifications"),
        Map.entry("doDaylightCycle", "advance_time"),
        Map.entry("doEntityDrops", "entity_drops"),
        Map.entry("doImmediateRespawn", "immediate_respawn"),
        Map.entry("doInsomnia", "spawn_phantoms"),
        Map.entry("doLimitedCrafting", "limited_crafting"),
        Map.entry("doMobLoot", "mob_drops"),
        Map.entry("doMobSpawning", "spawn_mobs"),
        Map.entry("doPatrolSpawning", "spawn_patrols"),
        Map.entry("doTileDrops", "block_drops"),
        Map.entry("doTraderSpawning", "spawn_wandering_traders"),
        Map.entry("doVinesSpread", "spread_vines"),
        Map.entry("doWardenSpawning", "spawn_wardens"),
        Map.entry("doWeatherCycle", "advance_weather"),
        Map.entry("drowningDamage", "drowning_damage"),
        Map.entry("enderPearlsVanishOnDeath", "ender_pearls_vanish_on_death"),
        Map.entry("fallDamage", "fall_damage"),
        Map.entry("fireDamage", "fire_damage"),
        Map.entry("forgiveDeadPlayers", "forgive_dead_players"),
        Map.entry("freezeDamage", "freeze_damage"),
        Map.entry("globalSoundEvents", "global_sound_events"),
        Map.entry("keepInventory", "keep_inventory"),
        Map.entry("lavaSourceConversion", "lava_source_conversion"),
        Map.entry("locatorBar", "locator_bar"),
        Map.entry("logAdminCommands", "log_admin_commands"),
        Map.entry("maxCommandChainLength", "max_command_sequence_length"),
        Map.entry("maxCommandForkCount", "max_command_forks"),
        Map.entry("maxEntityCramming", "max_entity_cramming"),
        Map.entry("minecartMaxSpeed", "max_minecart_speed"),
        Map.entry("mobExplosionDropDecay", "mob_explosion_drop_decay"),
        Map.entry("mobGriefing", "mob_griefing"),
        Map.entry("naturalRegeneration", "natural_health_regeneration"),
        Map.entry("playersNetherPortalCreativeDelay", "players_nether_portal_creative_delay"),
        Map.entry("playersNetherPortalDefaultDelay", "players_nether_portal_default_delay"),
        Map.entry("playersSleepingPercentage", "players_sleeping_percentage"),
        Map.entry("projectilesCanBreakBlocks", "projectiles_can_break_blocks"),
        Map.entry("randomTickSpeed", "random_tick_speed"),
        Map.entry("reducedDebugInfo", "reduced_debug_info"),
        Map.entry("sendCommandFeedback", "send_command_feedback"),
        Map.entry("showDeathMessages", "show_death_messages"),
        Map.entry("snowAccumulationHeight", "max_snow_accumulation_height"),
        Map.entry("spawnMonsters", "spawn_monsters"),
        Map.entry("spawnRadius", "respawn_radius"),
        Map.entry("spawnerBlocksEnabled", "spawner_blocks_work"),
        Map.entry("spectatorsGenerateChunks", "spectators_generate_chunks"),
        Map.entry("tntExplodes", "tnt_explodes"),
        Map.entry("tntExplosionDropDecay", "tnt_explosion_drop_decay"),
        Map.entry("universalAnger", "universal_anger"),
        Map.entry("waterSourceConversion", "water_source_conversion")
    );

    private NativeGameRuleIds() {
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        if (!ParityConfig.NATIVE_GAMERULE_IDS.get()) {
            return;
        }
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();
        CommandNode<CommandSourceStack> gamerule = dispatcher.getRoot().getChild("gamerule");
        if (gamerule == null) {
            return;
        }
        for (Map.Entry<String, String> e : NATIVE_IDS.entrySet()) {
            CommandNode<CommandSourceStack> rule = gamerule.getChild(e.getKey());
            if (rule == null || gamerule.getChild(e.getValue()) != null) {
                continue;
            }
            LiteralArgumentBuilder<CommandSourceStack> alias = LiteralArgumentBuilder.<CommandSourceStack>literal(e.getValue())
                .requires(rule.getRequirement())
                .executes(rule.getCommand());
            for (CommandNode<CommandSourceStack> child : rule.getChildren()) {
                alias.then(child);
            }
            gamerule.addChild(alias.build());
        }
    }
}
