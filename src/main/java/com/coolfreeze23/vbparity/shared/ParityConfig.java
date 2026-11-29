package com.coolfreeze23.vbparity.shared;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * vbparity-common.toml. Every switch here turns on a native mechanic that also changes vanilla content, the same way
 * the current game changed it. All default to on (native behaviour); a pack can turn one off to keep 1.21.1 vanilla.
 */
public final class ParityConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.BooleanValue NATIVE_WANDERING_TRADER;
    public static final ModConfigSpec.BooleanValue NATIVE_WOLF_FOOD;
    public static final ModConfigSpec.BooleanValue GOLDEN_DANDELION;
    public static final ModConfigSpec.BooleanValue NATIVE_COMPOSTER_ROLL;
    public static final ModConfigSpec.BooleanValue NATIVE_MOB_CAP;
    public static final ModConfigSpec.BooleanValue NATIVE_CHUNK_GENERATION_SPAWNS;
    public static final ModConfigSpec.BooleanValue NATIVE_ZOMBIE_VILLAGER_CONVERSION;
    public static final ModConfigSpec.BooleanValue NATIVE_GAMERULES;
    public static final ModConfigSpec.BooleanValue NATIVE_WITCH_HUT_CATS;
    public static final ModConfigSpec.BooleanValue NATIVE_HUGE_MUSHROOMS;
    public static final ModConfigSpec.BooleanValue NATIVE_LUNGE_GRACE;
    public static final ModConfigSpec.BooleanValue NATIVE_FROG_SENSOR_DELAY;
    public static final ModConfigSpec.BooleanValue NATIVE_WOLF_ARMOR_SHEARING;
    public static final ModConfigSpec.BooleanValue NATIVE_VANILLA_TAGS;
    public static final ModConfigSpec.BooleanValue NATIVE_FALL_SUBTITLES;
    public static final ModConfigSpec.BooleanValue NATIVE_BABY_ZOMBIE_ARMS;
    public static final ModConfigSpec.BooleanValue NATIVE_ITEM_COMPONENTS;
    public static final ModConfigSpec.BooleanValue NATIVE_GAMERULE_IDS;
    public static final ModConfigSpec.BooleanValue NATIVE_HOPPER_DEFAULTS;
    public static final ModConfigSpec.BooleanValue NATIVE_TREES_REPLACE_FLOWERS;
    public static final ModConfigSpec.BooleanValue NATIVE_SAPLING_BONEMEAL;
    public static final ModConfigSpec.BooleanValue NATIVE_BLOCK_BOUNCE;
    public static final ModConfigSpec.BooleanValue NATIVE_DISPENSER_LEASH_SHEARS;
    public static final ModConfigSpec.BooleanValue NATIVE_SPAWN_DETAILS;
    public static final ModConfigSpec.BooleanValue NATIVE_MOB_CONVERSIONS;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        b.comment("Native mechanics that the current game changed for vanilla content too. On = exactly like the current game.")
            .push("native_vanilla_changes");
        NATIVE_WANDERING_TRADER = b.comment("Wandering trader offers: 2 buying + 2 uncommon + 5 common, from per-world random sequences.")
            .define("native_wandering_trader", true);
        NATIVE_WOLF_FOOD = b.comment("Wolves also eat fish and rabbit stew, as in the current game.")
            .define("native_wolf_food", true);
        GOLDEN_DANDELION = b.comment("The golden dandelion and its baby age lock.")
            .define("golden_dandelion", true);
        NATIVE_COMPOSTER_ROLL = b.comment("Composter chance rolled as an integer out of 100, as in the current game.")
            .define("native_composter_roll", true);
        NATIVE_MOB_CAP = b.comment("Natural spawning checks the global mob cap once per tick, as in the current game.")
            .define("native_mob_cap", true);
        NATIVE_CHUNK_GENERATION_SPAWNS = b.comment("No animals spawn with new chunks while doMobSpawning is off.")
            .define("native_chunk_generation_spawns", true);
        NATIVE_ZOMBIE_VILLAGER_CONVERSION = b.comment("Villagers turned into zombie villagers get no new equipment roll.")
            .define("native_zombie_villager_conversion", true);
        NATIVE_GAMERULES = b.comment("Registers the current game's tntExplodes and spawnMonsters gamerules.")
            .define("native_gamerules", true);
        NATIVE_WITCH_HUT_CATS = b.comment("Witch hut cats behave as in the current game (random colour; vanilla bug MC-147659 that NeoForge fixes).")
            .define("native_witch_hut_cats", true);
        NATIVE_HUGE_MUSHROOMS = b.comment("Huge mushrooms only replace what the current game lets them replace.")
            .define("native_huge_mushrooms", true);
        NATIVE_LUNGE_GRACE = b.comment("The lunge dash's fall-damage grace applies to every mob, not only players.")
            .define("native_lunge_grace", true);
        NATIVE_FROG_SENSOR_DELAY = b.comment("Frog and tadpole brain sensors draw their start delay from the mob's own random, as in the current game.")
            .define("native_frog_sensor_delay", true);
        NATIVE_WOLF_ARMOR_SHEARING = b.comment("Shearing wolf armor works like all equipment shearing in the current game (drop point, shear game event, player_sheared_equipment and its Shear Brilliance advancement trigger).")
            .define("native_wolf_armor_shearing", true);
        NATIVE_VANILLA_TAGS = b.comment("Vanilla block tags get the current game's members (small flowers replaceable by trees, saplings and flowers mineable with an axe, and so on). Applied when a world loads.")
            .define("native_vanilla_tags", true);
        NATIVE_FALL_SUBTITLES = b.comment("Every block fall sound gets the current game's fall subtitle. Applied when resources load.")
            .define("native_fall_subtitles", true);
        NATIVE_BABY_ZOMBIE_ARMS = b.comment("Baby zombies holding an item keep their arms down, as in the current game.")
            .define("native_baby_zombie_arms", true);
        NATIVE_ITEM_COMPONENTS = b.comment("Swords get the current game's tool rules and animal armour has no enchantability, as in the current game. Applied at startup.")
            .define("native_item_components", true);
        NATIVE_GAMERULE_IDS = b.comment("Gamerules also answer to the current game's snake_case ids in commands (locator_bar, keep_inventory, ...).")
            .define("native_gamerule_ids", true);
        NATIVE_HOPPER_DEFAULTS = b.comment("A hopper saved without a transfer cooldown loads with the current game's 'no cooldown' value (-1).")
            .define("native_hopper_defaults", true);
        NATIVE_TREES_REPLACE_FLOWERS = b.comment("Growing trees replace small flowers in their way, as in the current game.")
            .define("native_trees_replace_flowers", true);
        NATIVE_SAPLING_BONEMEAL = b.comment("Bone meal is refused on a sapling whose tree would start above the build limit, as in the current game.")
            .define("native_sapling_bonemeal", true);
        NATIVE_BLOCK_BOUNCE = b.comment("Slime blocks and beds bounce every entity with the current game's formula (bed 0.75, gravity and drag compensation).")
            .define("native_block_bounce", true);
        NATIVE_DISPENSER_LEASH_SHEARS = b.comment("A shears dispenser cuts a mob's leashes before shearing it, as in the current game (always on for sulfur cubes).")
            .define("native_dispenser_leash_shears", true);
        NATIVE_SPAWN_DETAILS = b.comment("Spawn details as in the current game: zombie reinforcements are the caller's own kind, leader zombies",
                "spawn at full health, trial spawners skip the block-below check, and mobs keep away from the world spawn only in its dimension.")
            .define("native_spawn_details", true);
        NATIVE_MOB_CONVERSIONS = b.comment("Mob conversions (zombie to drowned, villager to witch, slime splits and the rest) carry over what the current game",
                "carries over: effects, absorption, leash, passengers, tags, team, name, persistence and equipment as the current game decides.")
            .define("native_mob_conversions", true);
        b.pop();
        SPEC = b.build();
    }

    /** A switch's value, or its default while the config file is not loaded yet (early resource loading). */
    public static boolean on(ModConfigSpec.BooleanValue value) {
        return SPEC.isLoaded() ? value.get() : value.getDefault();
    }

    private ParityConfig() {
    }
}
