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
    // hostile and boss mobs
    public static final ModConfigSpec.BooleanValue NATIVE_INFESTATION_SPAWNER_RULE;
    public static final ModConfigSpec.BooleanValue NATIVE_GHAST_MOVEMENT;
    public static final ModConfigSpec.BooleanValue NATIVE_FLYING_TRAVEL;
    public static final ModConfigSpec.BooleanValue NATIVE_WITCH_THROW;
    public static final ModConfigSpec.BooleanValue NATIVE_CLIMBER_ARRIVAL;
    public static final ModConfigSpec.BooleanValue NATIVE_SLIME_SQUISH;
    public static final ModConfigSpec.BooleanValue NATIVE_SWELL_GOAL;
    public static final ModConfigSpec.BooleanValue NATIVE_VEX_OWNER;
    public static final ModConfigSpec.BooleanValue NATIVE_CHARGED_CREEPER_LOOT;
    public static final ModConfigSpec.BooleanValue NATIVE_DATAPACK_TAGS;
    public static final ModConfigSpec.BooleanValue NATIVE_HURTING_PROJECTILE_TICK;
    public static final ModConfigSpec.BooleanValue NATIVE_WITHER_SKULL_SPAWN;
    public static final ModConfigSpec.BooleanValue NATIVE_DRAGON_PERCH_KNOCKBACK;
    public static final ModConfigSpec.BooleanValue NATIVE_DRAGON_DEATH_PARTS;
    public static final ModConfigSpec.BooleanValue NATIVE_DRAGON_SAVED_STATE;
    public static final ModConfigSpec.BooleanValue NATIVE_DRAGON_FIGHT_LOAD_CHECK;
    public static final ModConfigSpec.BooleanValue NATIVE_DRAGON_RESPAWN_PERSISTENCE;
    public static final ModConfigSpec.BooleanValue NATIVE_RESPAWN_CRYSTAL_RADIUS;
    public static final ModConfigSpec.BooleanValue NATIVE_EXIT_PORTAL_DROPS;
    public static final ModConfigSpec.BooleanValue NATIVE_EXIT_PORTAL_PLACEMENT;
    public static final ModConfigSpec.BooleanValue NATIVE_GATEWAY_REFILL;
    public static final ModConfigSpec.BooleanValue NATIVE_DRAGON_FIGHT_DIMENSIONS;
    public static final ModConfigSpec.BooleanValue NATIVE_RAID_LEADER_CLEANUP;
    public static final ModConfigSpec.BooleanValue NATIVE_RAIDER_BANNER_GOAL;
    public static final ModConfigSpec.BooleanValue NATIVE_SHULKER_PEEK_DIMENSIONS;
    public static final ModConfigSpec.BooleanValue NATIVE_SHULKER_SCALED_BOUNDS;
    public static final ModConfigSpec.BooleanValue NATIVE_SHULKER_BULLET_TICK;
    public static final ModConfigSpec.BooleanValue NATIVE_RAVAGER_ROAR;
    public static final ModConfigSpec.BooleanValue NATIVE_PATROL_SPAWNER;
    public static final ModConfigSpec.BooleanValue NATIVE_PHANTOM_SPAWNER_RNG;
    public static final ModConfigSpec.BooleanValue NATIVE_OMINOUS_BANNER;
    public static final ModConfigSpec.BooleanValue NATIVE_BREEZE_SHOOT;
    public static final ModConfigSpec.BooleanValue NATIVE_BREEZE_TARGET_MEMORY;
    public static final ModConfigSpec.BooleanValue NATIVE_BREEZE_LONG_JUMP;
    public static final ModConfigSpec.BooleanValue NATIVE_BREEZE_ANIMATIONS;
    public static final ModConfigSpec.BooleanValue NATIVE_END_AMBIENT_LIGHT;
    public static final ModConfigSpec.BooleanValue NATIVE_HOSTILE_SPAWN_PLACEMENTS;
    public static final ModConfigSpec.BooleanValue NATIVE_FIREBALL_RENDER;
    public static final ModConfigSpec.BooleanValue NATIVE_TRIAL_CHAMBERS;
    public static final ModConfigSpec.BooleanValue NATIVE_CHEST_LOOT;
    public static final ModConfigSpec.BooleanValue NATIVE_NAME_TAG_RECIPE;
    public static final ModConfigSpec.BooleanValue NATIVE_HORSE_CARROTS;
    public static final ModConfigSpec.BooleanValue NATIVE_END_WEATHER;
    public static final ModConfigSpec.BooleanValue NATIVE_LARGE_DRIPSTONE;
    public static final ModConfigSpec.BooleanValue NATIVE_SPAWN_SEARCH;
    public static final ModConfigSpec.BooleanValue NATIVE_VEGETATION_LISTS;
    public static final ModConfigSpec.BooleanValue NATIVE_STRONGHOLD_BIAS;
    public static final ModConfigSpec.BooleanValue NATIVE_POWER_FROST_WALKER;
    public static final ModConfigSpec.BooleanValue NATIVE_DAMAGE_TYPES;
    public static final ModConfigSpec.BooleanValue NATIVE_SKULL_NAMES;
    public static final ModConfigSpec.BooleanValue NATIVE_STONECUTTING;
    public static final ModConfigSpec.BooleanValue NATIVE_RECIPE_BOOK;
    public static final ModConfigSpec.BooleanValue NATIVE_LODESTONE_ADVANCEMENT;
    public static final ModConfigSpec.BooleanValue NATIVE_SKY_DARKEN;
    public static final ModConfigSpec.BooleanValue NATIVE_PER_DIMENSION_BORDER;
    public static final ModConfigSpec.BooleanValue NATIVE_STRUCTURE_TEMPLATES;
    public static final ModConfigSpec.BooleanValue NATIVE_AIR_PREDICATES;
    public static final ModConfigSpec.BooleanValue NATIVE_MANSION_ROOMS;
    public static final ModConfigSpec.BooleanValue NATIVE_SHIPWRECK_HEIGHT;
    public static final ModConfigSpec.BooleanValue NATIVE_BLOCK_AGE;
    public static final ModConfigSpec.BooleanValue NATIVE_KEEP_PERSISTENT_LEAVES;
    public static final ModConfigSpec.BooleanValue NATIVE_DUNGEON_MOB_PICK;
    public static final ModConfigSpec.BooleanValue NATIVE_UNDERWATER_MAGMA;
    public static final ModConfigSpec.BooleanValue NATIVE_LOCATE_WITHOUT_STRUCTURES;
    public static final ModConfigSpec.BooleanValue NATIVE_GENERATED_STRUCTURE_DIR;
    public static final ModConfigSpec.BooleanValue NATIVE_JIGSAW_PADDING_CHECK;
    public static final ModConfigSpec.BooleanValue NATIVE_ANGER_KILL_CREDIT;
    public static final ModConfigSpec.BooleanValue NATIVE_SUN_BURN;
    public static final ModConfigSpec.BooleanValue NATIVE_MOB_ITEM_PICKUP;
    public static final ModConfigSpec.BooleanValue NATIVE_DROWNED_NAVIGATION;
    public static final ModConfigSpec.BooleanValue NATIVE_DROWNED_TRIDENT;
    public static final ModConfigSpec.BooleanValue NATIVE_DROWNED_RIDING;
    public static final ModConfigSpec.BooleanValue NATIVE_BABY_DIMENSIONS;
    public static final ModConfigSpec.BooleanValue NATIVE_VILLAGER_TYPE_FINALIZE;
    public static final ModConfigSpec.BooleanValue NATIVE_BRAIN_FOLLOW_RANGE;
    public static final ModConfigSpec.BooleanValue NATIVE_PIGLIN_GROUP_HUNTING;
    public static final ModConfigSpec.BooleanValue NATIVE_ZOGLIN_BABIES;
    public static final ModConfigSpec.BooleanValue NATIVE_PIGLIN_INVENTORY_SLOTS;
    public static final ModConfigSpec.BooleanValue NATIVE_UNDEAD_SPAWN_PLACEMENTS;
    public static final ModConfigSpec.BooleanValue NATIVE_PIGLIN_ARM_POSE;
    public static final ModConfigSpec.BooleanValue NATIVE_LEASH_PERSISTENCE;
    public static final ModConfigSpec.BooleanValue NATIVE_MOB_MACE_SMASH;
    public static final ModConfigSpec.BooleanValue NATIVE_MACE_SMASH_DAMAGE_TYPE;
    public static final ModConfigSpec.BooleanValue NATIVE_MACE_KNOCKBACK_PREDICATE;
    public static final ModConfigSpec.BooleanValue NATIVE_ITEM_MOB_GRIEFING;
    public static final ModConfigSpec.BooleanValue NATIVE_VILLAGER_TRADES;
    public static final ModConfigSpec.BooleanValue NATIVE_MERCHANT_RANGE;
    public static final ModConfigSpec.BooleanValue NATIVE_VILLAGER_WHEAT_SHARING;
    public static final ModConfigSpec.BooleanValue NATIVE_VILLAGER_BED_CLAIMS;
    public static final ModConfigSpec.BooleanValue NATIVE_VILLAGER_BABY_DIMENSIONS;
    public static final ModConfigSpec.BooleanValue NATIVE_VILLAGER_FOLLOW_RANGE;
    public static final ModConfigSpec.BooleanValue NATIVE_VILLAGER_SNEAK_TRADE;
    public static final ModConfigSpec.BooleanValue NATIVE_VILLAGER_BREEDING_SPAWN;
    public static final ModConfigSpec.BooleanValue NATIVE_VILLAGER_LOOT_FLAG;
    public static final ModConfigSpec.BooleanValue NATIVE_VILLAGER_DATA;
    public static final ModConfigSpec.BooleanValue NATIVE_RAID_SPAWN_POSITION;
    public static final ModConfigSpec.BooleanValue NATIVE_RAID_BANNER_PICKUP;
    public static final ModConfigSpec.BooleanValue NATIVE_OMINOUS_ITEMS;
    public static final ModConfigSpec.BooleanValue NATIVE_WANDERING_TRADER_SPAWN;
    public static final ModConfigSpec.BooleanValue NATIVE_TRADER_LLAMA_TARGETS;
    public static final ModConfigSpec.BooleanValue NATIVE_TRADER_LLAMA_PERSISTENCE;
    public static final ModConfigSpec.BooleanValue NATIVE_GOLEM_STROLL_RNG;
    public static final ModConfigSpec.BooleanValue NATIVE_RANDOM_TICK_RANGE;
    public static final ModConfigSpec.BooleanValue NATIVE_INSIDE_BLOCK_PATH;
    public static final ModConfigSpec.BooleanValue NATIVE_TRIPWIRE;
    public static final ModConfigSpec.BooleanValue NATIVE_TRIPWIRE_HOOK;
    public static final ModConfigSpec.BooleanValue NATIVE_PISTON_DESTROY_ORDER;
    public static final ModConfigSpec.BooleanValue NATIVE_COMPARATOR_UPDATE_ORDER;
    public static final ModConfigSpec.BooleanValue NATIVE_BLOCK_UPDATE_ORDER;
    public static final ModConfigSpec.BooleanValue NATIVE_PLACE_ORDER;
    public static final ModConfigSpec.BooleanValue NATIVE_NO_TOOL_BLOCKS;
    public static final ModConfigSpec.BooleanValue NATIVE_BONEMEAL_TARGETS;
    public static final ModConfigSpec.BooleanValue NATIVE_AZALEA_PATHFINDING;
    public static final ModConfigSpec.BooleanValue NATIVE_MOVING_PISTON_SPAWN;
    public static final ModConfigSpec.BooleanValue NATIVE_BLOCK_SOUNDS;
    public static final ModConfigSpec.BooleanValue NATIVE_MAP_COLORS;
    public static final ModConfigSpec.BooleanValue NATIVE_SNOWY_SPREAD;
    public static final ModConfigSpec.BooleanValue NATIVE_BLOCK_INTERACT_LOOT;
    public static final ModConfigSpec.BooleanValue NATIVE_RNG_ORDER;
    public static final ModConfigSpec.BooleanValue NATIVE_BUBBLE_COLUMN_POSTPROCESS;
    public static final ModConfigSpec.BooleanValue NATIVE_BUBBLE_COLUMNS;
    public static final ModConfigSpec.BooleanValue NATIVE_FIRE_CONTACT;
    public static final ModConfigSpec.BooleanValue NATIVE_DEFAULT_ROTATION;
    public static final ModConfigSpec.BooleanValue NATIVE_CONTAINER_LOCK;
    public static final ModConfigSpec.BooleanValue NATIVE_BOOKSHELF_SLOTS;
    public static final ModConfigSpec.BooleanValue NATIVE_COMMAND_BLOCK_PLACEMENT;
    public static final ModConfigSpec.BooleanValue NATIVE_VANILLA_QUIRKS;
    public static final ModConfigSpec.BooleanValue NATIVE_DRAGON_EGG;
    public static final ModConfigSpec.BooleanValue NATIVE_EXPLOSION_XP;
    public static final ModConfigSpec.BooleanValue NATIVE_END_GATEWAY_PEARL;
    public static final ModConfigSpec.BooleanValue NATIVE_FROSTED_ICE_END;
    public static final ModConfigSpec.BooleanValue NATIVE_DAYLIGHT_DETECTOR;
    public static final ModConfigSpec.BooleanValue NATIVE_PORTAL_EXIT;
    public static final ModConfigSpec.BooleanValue NATIVE_DRIPSTONE_GROWTH;
    public static final ModConfigSpec.BooleanValue NATIVE_RAILS;
    public static final ModConfigSpec.BooleanValue NATIVE_SLIME_SNEAK;
    public static final ModConfigSpec.BooleanValue NATIVE_BEACON_VALIDATION;
    public static final ModConfigSpec.BooleanValue NATIVE_BEACON_SHIFT_CLICK;
    public static final ModConfigSpec.BooleanValue NATIVE_SECTION_FLUID_COUNTS;
    public static final ModConfigSpec.BooleanValue NATIVE_TRIAL_SPAWNER;
    public static final ModConfigSpec.BooleanValue NATIVE_FLUID_SOUNDS;
    public static final ModConfigSpec.BooleanValue NATIVE_BLOCK_DETAILS;
    public static final ModConfigSpec.BooleanValue NATIVE_MINECART_RIDER_PUSH;
    public static final ModConfigSpec.BooleanValue NATIVE_FURNACE_MINECART;
    public static final ModConfigSpec.BooleanValue NATIVE_VEHICLE_EXPLOSIONS;
    public static final ModConfigSpec.BooleanValue NATIVE_MINECART_PHYSICS;
    public static final ModConfigSpec.BooleanValue NATIVE_TNT_MINECART;
    public static final ModConfigSpec.BooleanValue NATIVE_MINECART_DETAILS;
    public static final ModConfigSpec.BooleanValue NATIVE_SHEEP_GRAZING;
    public static final ModConfigSpec.BooleanValue NATIVE_BEE_FORAGING;
    public static final ModConfigSpec.BooleanValue NATIVE_BEE_FLOWER_EFFECTS;
    public static final ModConfigSpec.BooleanValue NATIVE_BEEHIVE_EXPLOSION_ANGER;
    public static final ModConfigSpec.BooleanValue NATIVE_FLYING_DRAG;
    public static final ModConfigSpec.BooleanValue NATIVE_WORLDGEN_NEST_SHUFFLE;
    public static final ModConfigSpec.BooleanValue NATIVE_FOLLOW_RANGES;
    public static final ModConfigSpec.BooleanValue NATIVE_SADDLE_DROP;
    public static final ModConfigSpec.BooleanValue NATIVE_MOOSHROOM_STEW;
    public static final ModConfigSpec.BooleanValue NATIVE_RABBIT_HOPS;
    public static final ModConfigSpec.BooleanValue NATIVE_ANIMAL_DISMOUNT;
    public static final ModConfigSpec.BooleanValue NATIVE_GIFT_LOOT;
    public static final ModConfigSpec.BooleanValue NATIVE_ARMADILLO_SHEDDING;
    // v-sweep mobs
    public static final ModConfigSpec.BooleanValue NATIVE_SHEAR_FLOW;
    public static final ModConfigSpec.BooleanValue NATIVE_EXPLOSION_BLOCK_PARTICLES;
    public static final ModConfigSpec.BooleanValue NATIVE_COLLAR_DYE_COMPONENT;

    public static final ModConfigSpec.BooleanValue NATIVE_SHEARING_LOOT;
    public static final ModConfigSpec.BooleanValue NATIVE_SHEEP_LOOT;
    public static final ModConfigSpec.BooleanValue NATIVE_BAT_SPAWNING;
    public static final ModConfigSpec.BooleanValue NATIVE_MOB_DATA;
    public static final ModConfigSpec.BooleanValue NATIVE_MOB_RNG_SOURCES;
    public static final ModConfigSpec.BooleanValue NATIVE_WATER_CREATURE_BABIES;
    public static final ModConfigSpec.BooleanValue NATIVE_SALMON_SIZES;
    public static final ModConfigSpec.BooleanValue NATIVE_DOLPHIN_AI;
    public static final ModConfigSpec.BooleanValue NATIVE_SQUID_SWIM;
    public static final ModConfigSpec.BooleanValue NATIVE_BUCKET_DROPS_LEASH;
    public static final ModConfigSpec.BooleanValue NATIVE_BUCKET_RELEASE_ORDER;
    public static final ModConfigSpec.BooleanValue NATIVE_NEUTRAL_ANGER;
    public static final ModConfigSpec.BooleanValue NATIVE_PET_ALLIANCE;
    public static final ModConfigSpec.BooleanValue NATIVE_PET_OWNER_LOOKUP;
    public static final ModConfigSpec.BooleanValue NATIVE_FOX_POUNCE;
    public static final ModConfigSpec.BooleanValue NATIVE_POLAR_BEAR_CUBS;
    public static final ModConfigSpec.BooleanValue NATIVE_PARROT_IMITATIONS;
    public static final ModConfigSpec.BooleanValue NATIVE_MOUNT_FALL_DAMAGE;
    public static final ModConfigSpec.BooleanValue NATIVE_SKELETON_HORSE;
    public static final ModConfigSpec.BooleanValue NATIVE_GOAT_RAM_GRIEFING;
    public static final ModConfigSpec.BooleanValue NATIVE_GOAT_HORNS;
    public static final ModConfigSpec.BooleanValue NATIVE_STRIDER_WARMTH;
    public static final ModConfigSpec.BooleanValue NATIVE_HORSE_ARMOR_SOUND;
    public static final ModConfigSpec.BooleanValue NATIVE_ITEM_RESTING_BLOCK_EFFECTS;
    public static final ModConfigSpec.BooleanValue NATIVE_ITEM_EXPLOSION_RULES;
    public static final ModConfigSpec.BooleanValue NATIVE_ITEM_LAVA_SOUND;
    public static final ModConfigSpec.BooleanValue NATIVE_PICKUP_STAT;
    public static final ModConfigSpec.BooleanValue NATIVE_XP_ORB_FOLLOW;
    public static final ModConfigSpec.BooleanValue NATIVE_XP_ORB_PHYSICS;
    public static final ModConfigSpec.BooleanValue NATIVE_KILL_CREDIT;
    public static final ModConfigSpec.BooleanValue NATIVE_SPAWNER_XP;
    public static final ModConfigSpec.BooleanValue NATIVE_FALL_DAMAGE;
    public static final ModConfigSpec.BooleanValue NATIVE_SLIME_SNEAK_LANDING;
    public static final ModConfigSpec.BooleanValue NATIVE_JUMP_VELOCITY;
    public static final ModConfigSpec.BooleanValue NATIVE_GLIDE_CLIMBABLE;
    public static final ModConfigSpec.BooleanValue NATIVE_SPRINT_RULES;
    public static final ModConfigSpec.BooleanValue NATIVE_PLAYER_IMPULSE_CONTEXT;
    public static final ModConfigSpec.BooleanValue NATIVE_RIPTIDE_PASSENGER;
    public static final ModConfigSpec.BooleanValue NATIVE_VELOCITY_CUTOFF;
    public static final ModConfigSpec.BooleanValue NATIVE_MOVE_DETAILS;
    public static final ModConfigSpec.BooleanValue NATIVE_FLIGHT_TOGGLE;
    public static final ModConfigSpec.BooleanValue NATIVE_POWDER_SNOW_CLIMB;
    public static final ModConfigSpec.BooleanValue NATIVE_POSE_PRIORITY;
    public static final ModConfigSpec.BooleanValue NATIVE_SWEEP_ATTACK;
    public static final ModConfigSpec.BooleanValue NATIVE_DEFLECT_COOLDOWN;
    public static final ModConfigSpec.BooleanValue NATIVE_ATTACK_REACH;
    public static final ModConfigSpec.BooleanValue NATIVE_HURT_TRIGGER_VALUES;
    public static final ModConfigSpec.BooleanValue NATIVE_THORNS_SOUND;
    public static final ModConfigSpec.BooleanValue NATIVE_SHIELD_BREAK_SOUND;
    public static final ModConfigSpec.BooleanValue NATIVE_GOAT_RAM_BLOCK;
    public static final ModConfigSpec.BooleanValue NATIVE_CROSSBOW_LOADING;
    public static final ModConfigSpec.BooleanValue NATIVE_HOE_FACE;
    public static final ModConfigSpec.BooleanValue NATIVE_ARROW_FLIGHT;
    public static final ModConfigSpec.BooleanValue NATIVE_TRIDENT_RETURN;
    public static final ModConfigSpec.BooleanValue NATIVE_SHEARS_STAT;
    public static final ModConfigSpec.BooleanValue NATIVE_SPECTRAL_TRAIL;
    public static final ModConfigSpec.BooleanValue NATIVE_THROWABLE_TICK;
    public static final ModConfigSpec.BooleanValue NATIVE_BUCKET_SNEAK;
    public static final ModConfigSpec.BooleanValue NATIVE_FIREWORK_GLIDING;
    public static final ModConfigSpec.BooleanValue NATIVE_END_PORTAL_INTERIOR;
    public static final ModConfigSpec.BooleanValue NATIVE_MAP_PUMPKIN;
    public static final ModConfigSpec.BooleanValue NATIVE_CONSUME_GAME_EVENTS;
    public static final ModConfigSpec.BooleanValue NATIVE_FISHING_HOOK_TARGETS;
    public static final ModConfigSpec.BooleanValue NATIVE_SEAGRASS_BONEMEAL;
    public static final ModConfigSpec.BooleanValue NATIVE_PLACEMENT_CONTEXT;
    public static final ModConfigSpec.BooleanValue NATIVE_NAMED_HANGING_ENTITIES;
    public static final ModConfigSpec.BooleanValue NATIVE_MOB_BUCKET_SOUND;
    public static final ModConfigSpec.BooleanValue NATIVE_FIREWORK_DISPENSE;
    public static final ModConfigSpec.BooleanValue NATIVE_MAP_DECORATIONS;
    public static final ModConfigSpec.BooleanValue NATIVE_VANISHING_ARMOR_STAND;
    public static final ModConfigSpec.BooleanValue NATIVE_EQUIP_LOCATION_EFFECTS;
    public static final ModConfigSpec.BooleanValue NATIVE_OWNERLESS_TRIDENT;
    public static final ModConfigSpec.BooleanValue NATIVE_UNBREAKING_APPROX;
    public static final ModConfigSpec.BooleanValue NATIVE_ENCHANT_SCREEN;
    public static final ModConfigSpec.BooleanValue NATIVE_STEW_DURATIONS;
    public static final ModConfigSpec.BooleanValue NATIVE_SPLASH_POTIONS;
    public static final ModConfigSpec.BooleanValue NATIVE_POTION_DURATION_SCALE;
    public static final ModConfigSpec.BooleanValue NATIVE_EFFECT_EXPIRY;
    public static final ModConfigSpec.BooleanValue NATIVE_WEAVING_CENTRE;
    public static final ModConfigSpec.BooleanValue NATIVE_FOOD_EFFECT_ROLLS;
    public static final ModConfigSpec.BooleanValue NATIVE_ANVIL;
    public static final ModConfigSpec.BooleanValue NATIVE_CHORUS_TELEPORT;
    public static final ModConfigSpec.BooleanValue NATIVE_OMINOUS_BOTTLE_FOOD;
    public static final ModConfigSpec.BooleanValue NATIVE_ELYTRA_RNG;
    public static final ModConfigSpec.BooleanValue NATIVE_RARITY;
    public static final ModConfigSpec.BooleanValue NATIVE_RECIPE_BOOK_SPECIALS;
    public static final ModConfigSpec.BooleanValue NATIVE_CTRL_Q;
    public static final ModConfigSpec.BooleanValue NATIVE_ENTITY_PICK;
    public static final ModConfigSpec.BooleanValue NATIVE_CREATIVE_DROP;
    public static final ModConfigSpec.BooleanValue NATIVE_RECIPE_BOOK_PLACEMENT;
    public static final ModConfigSpec.BooleanValue NATIVE_STONECUTTER_ORDER;
    public static final ModConfigSpec.BooleanValue NATIVE_PLAYER_DATA;
    public static final ModConfigSpec.BooleanValue NATIVE_PLAYER_FIXES;

    // vanilla-systems: server, chunks, gamerules, players, attributes (systems.core)
    public static final ModConfigSpec.BooleanValue NATIVE_NO_SPAWN_CHUNKS;
    public static final ModConfigSpec.BooleanValue NATIVE_DIMENSION_ACTIVITY;
    public static final ModConfigSpec.BooleanValue NATIVE_PERSISTENT_PORTAL_TICKETS;
    public static final ModConfigSpec.BooleanValue NATIVE_FIRE_SPREAD_RADIUS;
    public static final ModConfigSpec.BooleanValue NATIVE_PAUSE_WHEN_EMPTY;
    public static final ModConfigSpec.BooleanValue NATIVE_MANAGEMENT_SERVER;
    public static final ModConfigSpec.BooleanValue NATIVE_MOB_DIMENSIONS;
    public static final ModConfigSpec.BooleanValue NATIVE_PVP_GAMERULE;
    public static final ModConfigSpec.BooleanValue NATIVE_NETHER_PORTAL_GAMERULE;
    public static final ModConfigSpec.BooleanValue NATIVE_COMMAND_BLOCKS_GAMERULE;
    public static final ModConfigSpec.BooleanValue NATIVE_SPAWNER_BLOCKS_GAMERULE;
    public static final ModConfigSpec.BooleanValue NATIVE_PLAYER_MOVEMENT_GAMERULE;
    public static final ModConfigSpec.BooleanValue NATIVE_PORTAL_CREATIVE_DELAY;
    public static final ModConfigSpec.BooleanValue NATIVE_SPAWN_INVULNERABILITY;
    public static final ModConfigSpec.BooleanValue NATIVE_RESPAWN_SEARCH;
    public static final ModConfigSpec.BooleanValue NATIVE_SERVER_PROPERTIES;
    public static final ModConfigSpec.BooleanValue NATIVE_ATTRIBUTES;
    // vanilla-systems: commands (systems.command)
    public static final ModConfigSpec.BooleanValue NATIVE_COMMANDS;
    public static final ModConfigSpec.BooleanValue NATIVE_TEAM_COLOR;
    public static final ModConfigSpec.BooleanValue NATIVE_SELECTOR_OPTIONS;
    public static final ModConfigSpec.BooleanValue NATIVE_ITEM_ARGUMENT_VALIDATION;
    public static final ModConfigSpec.BooleanValue NATIVE_ITEM_PREDICATE_ARGUMENT;
    public static final ModConfigSpec.BooleanValue NATIVE_RESOLVED_COMMAND_TEXT;
    public static final ModConfigSpec.BooleanValue NATIVE_PLAYSOUND_DIMENSION;
    public static final ModConfigSpec.BooleanValue NATIVE_BAN_REASON;
    public static final ModConfigSpec.BooleanValue NATIVE_SPAWN_ROTATION;
    public static final ModConfigSpec.BooleanValue NATIVE_SCHEDULE_MACRO;
    public static final ModConfigSpec.BooleanValue NATIVE_GAMEMODE_DEFAULT;
    public static final ModConfigSpec.BooleanValue NATIVE_COMMAND_MESSAGES;
    public static final ModConfigSpec.BooleanValue NATIVE_DIALOGS;
    // vanilla-systems: world border, time, block commands (systems.time)
    public static final ModConfigSpec.BooleanValue NATIVE_WORLDBORDER;
    public static final ModConfigSpec.BooleanValue NATIVE_TIME;
    public static final ModConfigSpec.BooleanValue NATIVE_BLOCK_COMMANDS;
    // vanilla-systems: text and SNBT (systems.text)
    public static final ModConfigSpec.BooleanValue NATIVE_TEXT_COMPONENTS;
    public static final ModConfigSpec.BooleanValue NATIVE_SNBT;
    // v-sweep environment attributes (sweep.env)
    public static final ModConfigSpec.BooleanValue NATIVE_ENVIRONMENT_ATTRIBUTES;
    // vanilla-systems: data components (systems.component)
    public static final ModConfigSpec.BooleanValue NATIVE_COMPONENTS;
    // vanilla-systems: entity types and NBT keys (systems.entity)
    public static final ModConfigSpec.BooleanValue NATIVE_ENTITY_TYPES;
    public static final ModConfigSpec.BooleanValue NATIVE_NBT_KEYS;
    // v-sweep systems
    public static final ModConfigSpec.BooleanValue NATIVE_HURT_BY_MOB_MEMORY;
    public static final ModConfigSpec.BooleanValue NATIVE_CONDUIT_TARGET;
    public static final ModConfigSpec.BooleanValue NATIVE_STRUCTURE_BLOCK_STRICT;
    public static final ModConfigSpec.BooleanValue NATIVE_TRIAL_SPAWNER_CONFIGS;
    public static final ModConfigSpec.BooleanValue NATIVE_BOAT_TYPE_COMPAT;
    public static final ModConfigSpec.BooleanValue NATIVE_ITEM_SPAWN_COMPONENTS;
    public static final ModConfigSpec.BooleanValue NATIVE_BOUNCE_GAME_EVENT;
    public static final ModConfigSpec.BooleanValue NATIVE_SENSOR_RANGES;
    public static final ModConfigSpec.BooleanValue NATIVE_FLOAT_CONSTANTS;
    public static final ModConfigSpec.BooleanValue NATIVE_WALL_GATE_SUPPORT;
    // @@core-decl
    // @@command-decl
    // @@time-decl
    // @@text-decl
    // @@component-decl
    // @@entity-decl
    // residual entity
    public static final ModConfigSpec.BooleanValue NATIVE_PORTAL_COOLDOWNS;
    public static final ModConfigSpec.BooleanValue NATIVE_FIRE_IMMUNE_TICKS;
    public static final ModConfigSpec.BooleanValue NATIVE_MOUNT_EVENTS;
    public static final ModConfigSpec.BooleanValue NATIVE_ENTITY_TELEPORT;
    public static final ModConfigSpec.BooleanValue NATIVE_BOAT_PASSENGER_FLUIDS;
    public static final ModConfigSpec.BooleanValue NATIVE_FIRE_SOUNDS;
    public static final ModConfigSpec.BooleanValue NATIVE_ROTATION_CLAMP;
    public static final ModConfigSpec.BooleanValue NATIVE_VEHICLE_CLIENT_AUTHORITY;
    public static final ModConfigSpec.BooleanValue NATIVE_BREATHING;
    public static final ModConfigSpec.BooleanValue NATIVE_INPUT_ORDER;
    public static final ModConfigSpec.BooleanValue NATIVE_STEERED_NO_AI;
    public static final ModConfigSpec.BooleanValue NATIVE_EFFECT_PARTICLE_RNG;
    public static final ModConfigSpec.BooleanValue NATIVE_POOF_PARTICLES;
    public static final ModConfigSpec.BooleanValue NATIVE_DISMOUNT_FREE_POSITION;
    public static final ModConfigSpec.BooleanValue NATIVE_EQUIPMENT_TICK;
    public static final ModConfigSpec.BooleanValue NATIVE_FEEDING_EAT_SOUND;
    public static final ModConfigSpec.BooleanValue NATIVE_MOUNT_ROTATION_SNAP;
    public static final ModConfigSpec.BooleanValue NATIVE_PROJECTILE_HIT_TEST;
    public static final ModConfigSpec.BooleanValue NATIVE_PATH_BUDGET;
    public static final ModConfigSpec.BooleanValue NATIVE_PATH_RECOMPUTE;
    public static final ModConfigSpec.BooleanValue NATIVE_BIG_MOB_PATHS;
    public static final ModConfigSpec.BooleanValue NATIVE_SWIM_PATHS;
    public static final ModConfigSpec.BooleanValue NATIVE_MOVE_CONTROL_LIQUID;
    public static final ModConfigSpec.BooleanValue NATIVE_NEIGHBOUR_PATH_TYPES;
    public static final ModConfigSpec.BooleanValue NATIVE_WAYPOINT_ARRIVAL;
    public static final ModConfigSpec.BooleanValue NATIVE_HOME_BIAS;
    public static final ModConfigSpec.BooleanValue NATIVE_TARGET_SEARCH_AREA;
    public static final ModConfigSpec.BooleanValue NATIVE_VILLAGE_WALK_DOORS;
    public static final ModConfigSpec.BooleanValue NATIVE_PANIC_STOPS_PATH;
    public static final ModConfigSpec.BooleanValue NATIVE_SWIM_STROLL_RESTRICTION;
    public static final ModConfigSpec.BooleanValue NATIVE_TEMPTATION_MEMORY;
    public static final ModConfigSpec.BooleanValue NATIVE_SENSOR_START_DELAY;
    public static final ModConfigSpec.BooleanValue NATIVE_VILLAGER_BRAIN_REFRESH;
    public static final ModConfigSpec.BooleanValue NATIVE_RESPAWN_KEEPS_MODIFIERS;
    public static final ModConfigSpec.BooleanValue NATIVE_PASSENGER_ON_GROUND;

    public static final ModConfigSpec.BooleanValue NATIVE_BREATH_BAR;
    public static final ModConfigSpec.BooleanValue NATIVE_SOUND_DATA;
    public static final ModConfigSpec.BooleanValue NATIVE_MUSIC;
    public static final ModConfigSpec.BooleanValue NATIVE_FOG;
    public static final ModConfigSpec.BooleanValue NATIVE_LIGHTMAP;
    public static final ModConfigSpec.BooleanValue NATIVE_BLOCK_MODELS;
    public static final ModConfigSpec.BooleanValue NATIVE_TEXTURES;
    public static final ModConfigSpec.BooleanValue NATIVE_BABY_MODELS;
    public static final ModConfigSpec.BooleanValue NATIVE_MOB_MODELS;
    public static final ModConfigSpec.BooleanValue NATIVE_INACTIVITY_FPS;
    public static final ModConfigSpec.BooleanValue NATIVE_CURSOR_SHAPES;
    public static final ModConfigSpec.BooleanValue NATIVE_BORDERLESS_FULLSCREEN;
    public static final ModConfigSpec.BooleanValue NATIVE_BORDER_VIGNETTE;
    public static final ModConfigSpec.BooleanValue NATIVE_LANG;
    public static final ModConfigSpec.BooleanValue NATIVE_BAKED_BEDS_SIGNS;
    public static final ModConfigSpec.BooleanValue NATIVE_GRAPHICS_OPTIONS;
    public static final ModConfigSpec.BooleanValue NATIVE_CHUNK_FADE;
    public static final ModConfigSpec.BooleanValue NATIVE_TEXTURE_FILTERING;
    public static final ModConfigSpec.BooleanValue NATIVE_PROFILE_HEAD;
    public static final ModConfigSpec.BooleanValue NATIVE_DEBUG_SCREEN;
    public static final ModConfigSpec.BooleanValue NATIVE_SCREENS;
    public static final ModConfigSpec.BooleanValue NATIVE_ITEM_TOOLTIPS;
    public static final ModConfigSpec.BooleanValue NATIVE_ELYTRA_WING_SMOOTHING;
    public static final ModConfigSpec.BooleanValue NATIVE_SOUND_ENGINE;
    public static final ModConfigSpec.BooleanValue NATIVE_HAND_ANIMATION;
    public static final ModConfigSpec.BooleanValue NATIVE_BLOCK_ENTITY_RENDERERS;
    public static final ModConfigSpec.BooleanValue NATIVE_MENU_DATA;
    public static final ModConfigSpec.BooleanValue NATIVE_WORLD_OPTIONS;
    public static final ModConfigSpec.BooleanValue NATIVE_UI_SOUNDS;
    public static final ModConfigSpec.BooleanValue NATIVE_MULTIPLAYER_OPTIONS;
    public static final ModConfigSpec.BooleanValue NATIVE_DROPPED_ITEMS;
    public static final ModConfigSpec.BooleanValue NATIVE_ITEM_MODEL_DEFINITIONS;
    public static final ModConfigSpec.BooleanValue NATIVE_CLOCK_BEFORE_LEVELS;
    public static final ModConfigSpec.BooleanValue NATIVE_PLAYERS_ALWAYS_TICK;
    public static final ModConfigSpec.BooleanValue NATIVE_SPAWNING_CHUNKS;
    public static final ModConfigSpec.BooleanValue NATIVE_IMPULSE_SYNC;
    public static final ModConfigSpec.BooleanValue NATIVE_ITEM_SPAWN_RANDOM;
    public static final ModConfigSpec.BooleanValue NATIVE_BLOCKLIKE_EXPLOSION_RULES;
    public static final ModConfigSpec.BooleanValue NATIVE_EXPLOSION_PUSH;
    public static final ModConfigSpec.BooleanValue NATIVE_EXPLOSION_REDIRECTS_PROJECTILES;
    public static final ModConfigSpec.BooleanValue NATIVE_EXPLOSION_CENTRE_ENTITY;
    public static final ModConfigSpec.BooleanValue NATIVE_EXPLOSION_EXPOSURE_ONCE;
    public static final ModConfigSpec.BooleanValue NATIVE_EXPLOSION_FIRE_RANDOM;
    public static final ModConfigSpec.BooleanValue NATIVE_PROJECTILE_BORDER_HIT;
    public static final ModConfigSpec.BooleanValue NATIVE_PORTAL_FALL_RESET;
    public static final ModConfigSpec.BooleanValue NATIVE_NO_PHYSICS_COLLISION_RESET;
    public static final ModConfigSpec.BooleanValue NATIVE_BORDER_CLAMP;
    public static final ModConfigSpec.BooleanValue NATIVE_BORDER_PREVIOUS_TICK_BOUNDS;
    public static final ModConfigSpec.BooleanValue NATIVE_DRAGON_PART_LOOKUPS;
    public static final ModConfigSpec.BooleanValue NATIVE_PARTICLE_POSITION_CONTEXT;
    public static final ModConfigSpec.BooleanValue NATIVE_EQUIP_EVENTS;
    public static final ModConfigSpec.BooleanValue NATIVE_JUKEBOX_REMOVAL_STOP;
    public static final ModConfigSpec.BooleanValue NATIVE_CLIENT_MOVE_AUTHORITY;
    // residual data code: advancements, loot functions, recipes
    public static final ModConfigSpec.BooleanValue NATIVE_STEPPING_ON_GROUND;
    public static final ModConfigSpec.BooleanValue NATIVE_GRANT_EVERYTHING_QUIET;
    public static final ModConfigSpec.BooleanValue NATIVE_AWARD_ORDER;
    public static final ModConfigSpec.BooleanValue NATIVE_INVENTORY_SLOT_COUNT;
    public static final ModConfigSpec.BooleanValue NATIVE_EXPLOSION_FALL_TRIGGER;
    public static final ModConfigSpec.BooleanValue NATIVE_REWARD_LUCK;
    public static final ModConfigSpec.BooleanValue NATIVE_EFFECTS_CHANGED_BATCH;
    public static final ModConfigSpec.BooleanValue NATIVE_CUBE_MOB_PREDICATE;
    public static final ModConfigSpec.BooleanValue NATIVE_SMELT_STACK_CAP;
    public static final ModConfigSpec.BooleanValue NATIVE_ENCHANT_RANDOMLY_COMPAT;
    public static final ModConfigSpec.BooleanValue NATIVE_RECIPE_FORMAT;
    public static final ModConfigSpec.BooleanValue NATIVE_RECIPE_ORDER;
    public static final ModConfigSpec.BooleanValue NATIVE_EMPTY_TAG_INGREDIENTS;
    public static final ModConfigSpec.BooleanValue NATIVE_RECIPE_COMMAND_COUNT;
    // leftover data code
    public static final ModConfigSpec.BooleanValue NATIVE_SPECIAL_RECIPE_FIELDS;
    public static final ModConfigSpec.BooleanValue NATIVE_RECIPE_NOTIFICATIONS;
    public static final ModConfigSpec.BooleanValue NATIVE_INPUT_PREDICATE;
    public static final ModConfigSpec.BooleanValue NATIVE_WORLDGEN_CONFIG_FIELDS;
    // rendering
    public static final ModConfigSpec.BooleanValue NATIVE_PARTICLE_CAP;
    public static final ModConfigSpec.BooleanValue NATIVE_BLOCK_VARIANT_PICK;
    public static final ModConfigSpec.BooleanValue NATIVE_SMOOTH_LIGHTING;
    public static final ModConfigSpec.BooleanValue NATIVE_ATLAS_MIPMAPS;
    public static final ModConfigSpec.BooleanValue NATIVE_MIPMAPS;
    public static final ModConfigSpec.BooleanValue NATIVE_GLINT_SCALE;
    public static final ModConfigSpec.BooleanValue NATIVE_ENTITY_SHADOWS;
    public static final ModConfigSpec.BooleanValue NATIVE_FIRE_OVERLAY_LIGHT;
    public static final ModConfigSpec.BooleanValue NATIVE_TNT_RENDER;
    public static final ModConfigSpec.BooleanValue NATIVE_CROSSED_ARMS_ITEM;
    public static final ModConfigSpec.BooleanValue NATIVE_STUCK_ITEMS;
    public static final ModConfigSpec.BooleanValue NATIVE_PARTICLE_COLOURS;
    public static final ModConfigSpec.BooleanValue NATIVE_ENTITY_CULLING;
    public static final ModConfigSpec.BooleanValue NATIVE_CLOCK_DIMENSION;
    public static final ModConfigSpec.BooleanValue NATIVE_DRAGON_DEATH;
    public static final ModConfigSpec.BooleanValue NATIVE_CHUNK_TRACKING_SHAPE;
    public static final ModConfigSpec.BooleanValue NATIVE_CODE_OF_CONDUCT;
    public static final ModConfigSpec.BooleanValue NATIVE_CHUNK_BATCH_CLAMP;
    public static final ModConfigSpec.BooleanValue NATIVE_RCON_OUTPUT;
    public static final ModConfigSpec.BooleanValue NATIVE_INTERACT_REACH;
    public static final ModConfigSpec.BooleanValue NATIVE_HARDCORE_SPECTATOR_RULE;
    public static final ModConfigSpec.BooleanValue NATIVE_SPAM_THROTTLE;
    public static final ModConfigSpec.BooleanValue NATIVE_IDLE_ACTIVITY;
    public static final ModConfigSpec.BooleanValue NATIVE_BUILD_MESSAGES;
    public static final ModConfigSpec.BooleanValue NATIVE_MOVE_CHECKS;
    public static final ModConfigSpec.BooleanValue NATIVE_TAB_LIST;
    public static final ModConfigSpec.BooleanValue NATIVE_TAB_HAT;
    public static final ModConfigSpec.BooleanValue NATIVE_FULL_VELOCITY_SYNC;
    public static final ModConfigSpec.BooleanValue NATIVE_COMMANDS_WITH_HIDDEN_CHAT;
    public static final ModConfigSpec.BooleanValue NATIVE_BOOK_PACKET_LIMITS;
    public static final ModConfigSpec.BooleanValue NATIVE_BLOCK_PREDICTION_TELEPORT;
    public static final ModConfigSpec.BooleanValue NATIVE_CHAT_RESTRICTIONS;
    public static final ModConfigSpec.BooleanValue NATIVE_CAULDRON_INTERACTIONS;
    public static final ModConfigSpec.BooleanValue NATIVE_FLINT_DISPENSE;
    public static final ModConfigSpec.BooleanValue NATIVE_SPAWN_EGG_DISPENSE;
    public static final ModConfigSpec.BooleanValue NATIVE_NBT_TEXT;
    public static final ModConfigSpec.BooleanValue NATIVE_TEXT_COMPONENT_VALIDATION;
    public static final ModConfigSpec.BooleanValue NATIVE_STAT_TIME_SUFFIX;
    public static final ModConfigSpec.BooleanValue NATIVE_PACK_METADATA;
    public static final ModConfigSpec.BooleanValue NATIVE_FIXED_BIOME_LOCATE_Y;
    public static final ModConfigSpec.BooleanValue NATIVE_CHARGED_PROJECTILE_CONTENTS;
    public static final ModConfigSpec.BooleanValue NATIVE_FLAT_LAYER_BLOCK;
    public static final ModConfigSpec.BooleanValue NATIVE_OBJECT_TEXT_RENDER;
    public static final ModConfigSpec.BooleanValue NATIVE_RESOURCE_OR_ID_ARGUMENTS;
    public static final ModConfigSpec.BooleanValue NATIVE_SUGGESTION_MATCHING;
    public static final ModConfigSpec.BooleanValue NATIVE_DRAGON_BREATH_POWER;
    public static final ModConfigSpec.BooleanValue NATIVE_DENSITY_FUNCTION_TYPES;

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
        // hostile and boss mobs
        NATIVE_INFESTATION_SPAWNER_RULE = b.comment("Silverfish and endermite spawners ignore the 5-block 'player too close' check, as in the current game.")
            .define("native_infestation_spawner_rule", true);
        NATIVE_GHAST_MOVEMENT = b.comment("Ghasts have the flying_speed attribute and test their path with the current game's swept block check.")
            .define("native_ghast_movement", true);
        NATIVE_FLYING_TRAVEL = b.comment("Ghasts and phantoms on the ground keep air drag (0.91) instead of block friction, as in the current game.")
            .define("native_flying_travel", true);
        NATIVE_WITCH_THROW = b.comment("Witches throw potions at 0.45 speed at 2 blocks or less, as in the current game.")
            .define("native_witch_throw", true);
        NATIVE_CLIMBER_ARRIVAL = b.comment("Climbing mobs reach a climb target within their own width (NeoForge's MC-94054 1-block minimum off), as in the current game.")
            .define("native_climber_arrival", true);
        NATIVE_SLIME_SQUISH = b.comment("Slime and magma cube squish is interpolated between ticks, as in the current game.")
            .define("native_slime_squish", true);
        NATIVE_SWELL_GOAL = b.comment("Creepers stop swelling at a dying target, as in the current game.")
            .define("native_swell_goal", true);
        NATIVE_VEX_OWNER = b.comment("Vexes save their owner, so they keep it after a reload, as in the current game.")
            .define("native_vex_owner", true);
        NATIVE_CHARGED_CREEPER_LOOT = b.comment("Charged-creeper heads come from the minecraft:charged_creeper loot tables, as in the current game.")
            .define("native_charged_creeper_loot", true);
        NATIVE_DATAPACK_TAGS = b.comment("The enderman stare disguise reads the current game's #gaze_disguise_equipment tag.")
            .define("native_datapack_tags", true);
        NATIVE_HURTING_PROJECTILE_TICK = b.comment("Fireballs, wither skulls and dragon fireballs move with the new velocity, to the exact hit point, before they hit, as in the current game.")
            .define("native_hurting_projectile_tick", true);
        NATIVE_WITHER_SKULL_SPAWN = b.comment("Wither skulls start with their hitbox at the head that shot them, as in the current game.")
            .define("native_wither_skull_spawn", true);
        NATIVE_DRAGON_PERCH_KNOCKBACK = b.comment("A perched or hovering ender dragon ignores knockback, as in the current game.")
            .define("native_dragon_perch_knockback", true);
        NATIVE_DRAGON_DEATH_PARTS = b.comment("The ender dragon's part hitboxes rise with it while it dies, as in the current game.")
            .define("native_dragon_death_parts", true);
        NATIVE_DRAGON_SAVED_STATE = b.comment("The ender dragon saves its perch damage counter, and a death timer past 200 still finishes the death.")
            .define("native_dragon_saved_state", true);
        NATIVE_DRAGON_FIGHT_LOAD_CHECK = b.comment("The dragon fight waits until the arena's entities are loaded, as in the current game.")
            .define("native_dragon_fight_load_check", true);
        NATIVE_DRAGON_RESPAWN_PERSISTENCE = b.comment("A dragon respawn in progress is saved and resumes after a reload; it stops when its crystals are gone.")
            .define("native_dragon_respawn_persistence", true);
        NATIVE_RESPAWN_CRYSTAL_RADIUS = b.comment("Respawn crystals are looked for 3 blocks from the exit portal centre, as in the current game.")
            .define("native_respawn_crystal_radius", true);
        NATIVE_EXIT_PORTAL_DROPS = b.comment("Activating the exit portal breaks the blocks in its way with drops, as in the current game.")
            .define("native_exit_portal_drops", true);
        NATIVE_EXIT_PORTAL_PLACEMENT = b.comment("A new exit portal stops its bedrock search at y 63 and never goes below the world bottom + 1, as in the current game.")
            .define("native_exit_portal_placement", true);
        NATIVE_GATEWAY_REFILL = b.comment("The end gateway list refills in the same seeded order once all 20 are used, as in the current game.")
            .define("native_gateway_refill", true);
        NATIVE_DRAGON_FIGHT_DIMENSIONS = b.comment("Dimension types can turn the dragon fight on or off with has_ender_dragon_fight, as in the current game.")
            .define("native_dragon_fight_dimensions", true);
        NATIVE_RAID_LEADER_CLEANUP = b.comment("A raid captain who leaves the raid is no longer its wave's leader, as in the current game.")
            .define("native_raid_leader_cleanup", true);
        NATIVE_RAIDER_BANNER_GOAL = b.comment("Alias of native_villages.native_raid_banner_pickup (one implementation); false here also turns that off.")
            .define("native_raider_banner_goal", true);
        NATIVE_SHULKER_PEEK_DIMENSIONS = b.comment("A floor shulker's eye height grows while it opens, as in the current game.")
            .define("native_shulker_peek_dimensions", true);
        NATIVE_SHULKER_SCALED_BOUNDS = b.comment("Scaled shulkers test attachment and lid pushes with a centred box, and slide by their scale when teleporting.")
            .define("native_shulker_scaled_bounds", true);
        NATIVE_SHULKER_BULLET_TICK = b.comment("Shulker bullets move before they hit and drop a target that is not in their dimension, as in the current game.")
            .define("native_shulker_bullet_tick", true);
        NATIVE_RAVAGER_ROAR = b.comment("The ravager roar spares armour stands without mob griefing and pushes players on their own client, as in the current game.")
            .define("native_ravager_roar", true);
        NATIVE_PATROL_SPAWNER = b.comment("The patrol spawner makes its random draws during the first five days too, as in the current game.")
            .define("native_patrol_spawner", true);
        NATIVE_PHANTOM_SPAWNER_RNG = b.comment("The phantom group size is rolled after the spawn checks, as in the current game (unless a mod sets the count).")
            .define("native_phantom_spawner_rng", true);
        NATIVE_OMINOUS_BANNER = b.comment("Alias of native_villages.native_ominous_items for the banner part (one implementation); false here also gives the 1.21.1 banner.")
            .define("native_ominous_banner", true);
        NATIVE_BREEZE_SHOOT = b.comment("Breezes always fire once charged, also at close range, from the current game's firing height.")
            .define("native_breeze_shoot", true);
        NATIVE_BREEZE_TARGET_MEMORY = b.comment("Breezes keep their target for 100 checks after losing sight of it, as in the current game.")
            .define("native_breeze_target_memory", true);
        NATIVE_BREEZE_LONG_JUMP = b.comment("Breeze long jumps use follow range, Jump Boost and the honey-block rule, as in the current game.")
            .define("native_breeze_long_jump", true);
        NATIVE_BREEZE_ANIMATIONS = b.comment("Breezes play the current game's idle, inhale and jump animations (client).")
            .define("native_breeze_animations", true);
        NATIVE_END_AMBIENT_LIGHT = b.comment("Brightness checks of mobs in the End use the current game's ambient light 0.25 (server side).")
            .define("native_end_ambient_light", true);
        NATIVE_HOSTILE_SPAWN_PLACEMENTS = b.comment("Breezes and zoglins spawn on the ground and natural wardens need darkness when a datapack spawns them naturally, as in the current game.",
                "One switch with native_undead.native_undead_spawn_placements: either one false gives 1.21.1 for all three (placement types read at startup).")
            .define("native_hostile_spawn_placements", true);
        NATIVE_FIREBALL_RENDER = b.comment("Fireballs are hidden for their first 2 ticks within 3.5 blocks of the camera (client).")
            .define("native_fireball_render", true);
        b.pop();
        b.comment("Native worldgen, world and vanilla data of the current game. On = exactly like the current game; off = 1.21.1 behaviour.")
            .push("native_world");
        NATIVE_TRIAL_CHAMBERS = b.comment("New trial chambers use the current game's rooms and pools (encounter hallways, beds, disposal chutes, waxed copper).")
            .define("native_trial_chambers", true);
        NATIVE_CHEST_LOOT = b.comment("Structure chests hold leather where saddles were (while saddles are craftable) and no name tags, as in the current game.")
            .define("native_chest_loot", true);
        NATIVE_NAME_TAG_RECIPE = b.comment("The name tag crafting recipe (paper and a metal nugget).")
            .define("native_name_tag_recipe", true);
        NATIVE_HORSE_CARROTS = b.comment("Horses, donkeys and mules eat carrots (heal 3, foal growth 60 ticks, temper 3).")
            .define("native_horse_carrots", true);
        NATIVE_END_WEATHER = b.comment("The End has no weather, also with VanillaBackport's End skylight.")
            .define("native_end_weather", true);
        NATIVE_LARGE_DRIPSTONE = b.comment("Large dripstone columns: radius at most 16 and the wind lean clamped to 16 minus the radius.")
            .define("native_large_dripstone", true);
        NATIVE_SPAWN_SEARCH = b.comment("New worlds score world spawn candidates as the current game does (climate fitness first, then distance).")
            .define("native_spawn_search", true);
        NATIVE_VEGETATION_LISTS = b.comment("Biome vegetation lists of the current game: no sugar cane in deep dark, dripstone caves, grove and snowy slopes, no pumpkins in mushroom fields, meadow grass.")
            .define("native_vegetation_lists", true);
        NATIVE_STRONGHOLD_BIAS = b.comment("Strongholds can be placed in cherry groves.")
            .define("native_stronghold_bias", true);
        NATIVE_POWER_FROST_WALKER = b.comment("Power adds 1.0 damage at level I (+0.5 per level), and Frost Walker does nothing while riding.")
            .define("native_power_frost_walker", true);
        NATIVE_DAMAGE_TYPES = b.comment("Mace smash attacks and ender pearl landings use the mace_smash and ender_pearl damage types.")
            .define("native_damage_types", true);
        NATIVE_SKULL_NAMES = b.comment("Renamed mob heads keep their name when broken.")
            .define("native_skull_names", true);
        NATIVE_STONECUTTING = b.comment("The current game's stonecutter recipes from stone and deepslate, and its stonecutter recipe ids.")
            .define("native_stonecutting", true);
        NATIVE_RECIPE_BOOK = b.comment("Recipe book categories and groups of the current game for vanilla recipes.")
            .define("native_recipe_book", true);
        NATIVE_LODESTONE_ADVANCEMENT = b.comment("Country Lode, Take Me Home is an Adventure advancement (while the native lodestone recipe is on).")
            .define("native_lodestone_advancement", true);
        NATIVE_SKY_DARKEN = b.comment("Sky light at dusk and dawn follows the current game's day timeline.")
            .define("native_sky_darken", true);
        NATIVE_PER_DIMENSION_BORDER = b.comment("Each dimension has its own world border; the shared border is copied into each dimension the first time a world loads.")
            .define("native_per_dimension_border", true);
        NATIVE_STRUCTURE_TEMPLATES = b.comment("Structure template fixes of the current game (woodland mansion leaves).")
            .define("native_structure_templates", true);
        NATIVE_AIR_PREDICATES = b.comment("Worldgen checks for air also accept cave air and void air, as the current game's #air checks do.")
            .define("native_air_predicates", true);
        NATIVE_MANSION_ROOMS = b.comment("Woodland mansion upper floors pick their 1x1 rooms from all five rooms (the allium greenhouse 1x1_b5 generates).")
            .define("native_mansion_rooms", true);
        NATIVE_SHIPWRECK_HEIGHT = b.comment("A shipwreck keeps the height its first chunk gave it in every other chunk it crosses, also after a reload.")
            .define("native_shipwreck_height", true);
        NATIVE_BLOCK_AGE = b.comment("Ruined portal ageing keeps the slab type (top, double) and the wall and stair properties of the block it moss-covers.")
            .define("native_block_age", true);
        NATIVE_KEEP_PERSISTENT_LEAVES = b.comment("Growing trees leave persistent (player-placed) leaves alone.")
            .define("native_keep_persistent_leaves", true);
        NATIVE_DUNGEON_MOB_PICK = b.comment("Dungeon spawners pick their mob with the current game's draw (one of skeleton, zombie, zombie, spider) while the monster room data map is the default one.")
            .define("native_dungeon_mob_pick", true);
        NATIVE_UNDERWATER_MAGMA = b.comment("Underwater magma only replaces blocks covered on all sides by full faces (not next to lava, plants, slabs...).")
            .define("native_underwater_magma", true);
        NATIVE_LOCATE_WITHOUT_STRUCTURES = b.comment("/locate structure finds nothing in worlds created with structures off.")
            .define("native_locate_without_structures", true);
        NATIVE_GENERATED_STRUCTURE_DIR = b.comment("Saved structure templates go to generated/<namespace>/structure (moved from the old structures folder once).")
            .define("native_generated_structure_dir", true);
        NATIVE_JIGSAW_PADDING_CHECK = b.comment("A jigsaw structure whose start piece is inside its dimension padding is not placed, as in the current game (datapacks only).")
            .define("native_jigsaw_padding_check", true);
        b.pop();
        b.comment("Native zombie, skeleton, piglin-family and mace behaviour of the current game. On = exactly like the current game; off = 1.21.1 behaviour.")
            .push("native_undead");
        NATIVE_ANGER_KILL_CREDIT = b.comment("Only real player (or tame wolf) damage gives a player-kill: angry zombified piglins and reloaded neutral mobs no longer count as killed by a player whatever kills them.")
            .define("native_anger_kill_credit", true);
        NATIVE_SUN_BURN = b.comment("Daylight burning as in the current game: the day is the clock (rain and thunder no longer stop it), only #burn_in_daylight mobs burn, after their movement,",
                "dying mobs don't, phantoms wear a head item instead of burning, zombified piglins are not sun-sensitive.")
            .define("native_sun_burn", true);
        NATIVE_MOB_ITEM_PICKUP = b.comment("Mobs pick up weapons by preferred-weapon tags and attack damage, armour by armor and toughness, wither skeletons refuse bows and crossbows,",
                "baby piglins don't want crossbows, and piglins stay neutral by #piglin_safe_armor.")
            .define("native_mob_item_pickup", true);
        NATIVE_DROWNED_NAVIGATION = b.comment("Drowned use amphibious navigation, swim only underwater and can break doors, as in the current game.")
            .define("native_drowned_navigation", true);
        NATIVE_DROWNED_TRIDENT = b.comment("Drowned throw the trident they hold (enchantments apply) and loyalty tridents return to them.")
            .define("native_drowned_trident", true);
        NATIVE_DROWNED_RIDING = b.comment("Riding drowned don't show the swim pose and turn with any mob they ride.")
            .define("native_drowned_riding", true);
        NATIVE_BABY_DIMENSIONS = b.comment("Baby zombies, husks, drowned, zombie villagers, zombified piglins, piglins, hoglins and zoglins have the current game's hitbox, eye height and seat.")
            .define("native_baby_dimensions", true);
        NATIVE_VILLAGER_TYPE_FINALIZE = b.comment("Villagers and zombie villagers whose type is final (villager data from structures, commands or saves, bred babies,",
                "cured or converted villagers) keep it; every other villager takes its biome's type when it spawns, whatever the reason.")
            .define("native_villager_type_finalize", true);
        NATIVE_BRAIN_FOLLOW_RANGE = b.comment("Piglin, piglin brute, hoglin, zoglin, warden and breeze sensors use the follow range; brutes have follow range 12 and wardens 24 (applied at startup).")
            .define("native_brain_follow_range", true);
        NATIVE_PIGLIN_GROUP_HUNTING = b.comment("Piglins start a hoglin hunt unless a visible piglin hunted recently (1.21.1: only when no other adult piglin is visible).")
            .define("native_piglin_group_hunting", true);
        NATIVE_ZOGLIN_BABIES = b.comment("Zoglins from eggs, commands and spawners are babies 20% of the time.")
            .define("native_zoglin_babies", true);
        NATIVE_PIGLIN_INVENTORY_SLOTS = b.comment("Commands reach a piglin's 8 inventory slots at 300-307.")
            .define("native_piglin_inventory_slots", true);
        NATIVE_UNDEAD_SPAWN_PLACEMENTS = b.comment("Alias of native_vanilla_changes.native_hostile_spawn_placements (one implementation); false here also turns that off.")
            .define("native_undead_spawn_placements", true);
        NATIVE_PIGLIN_ARM_POSE = b.comment("Piglins raise a loaded crossbow even when calm and lower an empty one.")
            .define("native_piglin_arm_pose", true);
        NATIVE_LEASH_PERSISTENCE = b.comment("A leashed mob never despawns.")
            .define("native_leash_persistence", true);
        NATIVE_MOB_MACE_SMASH = b.comment("Mobs falling with a mace get the smash damage bonus and do the smash (speed stop, fall-damage grace, sound, dust, area knockback).")
            .define("native_mob_mace_smash", true);
        NATIVE_MACE_SMASH_DAMAGE_TYPE = b.comment("Alias of native_world.native_damage_types for the mace part (one implementation); false here keeps player/mob attack damage for smashes.")
            .define("native_mace_smash_damage_type", true);
        NATIVE_MACE_KNOCKBACK_PREDICATE = b.comment("The smash knockback also spares pets of the target, allies of the attacker and creative-flying players.")
            .define("native_mace_knockback_predicate", true);
        NATIVE_ITEM_MOB_GRIEFING = b.comment("With mobGriefing off, damage caused by a mob does not destroy dropped items.")
            .define("native_item_mob_griefing", true);
        b.pop();
        b.comment("Native villagers, trading, raids, patrols and the wandering trader. On = exactly like the current game; off = 1.21.1 behaviour.")
            .push("native_villages");
        NATIVE_VILLAGER_TRADES = b.comment("Villager offers come from the current game's data-driven trade sets (every profession and level), drawn from",
                "per-world random sequences: the reworked cartographer, the 3-emerald cake and one random stew, librarian candles,",
                "the 12-use weaponsmith sword, native dye mixing, and restocks that skip the world's first day boundary.")
            .define("native_villager_trades", true);
        NATIVE_MERCHANT_RANGE = b.comment("The trading screen closes when the villager or wandering trader dies or is more than 4 blocks beyond reach.")
            .define("native_merchant_range", true);
        NATIVE_VILLAGER_WHEAT_SHARING = b.comment("Farmers with more than 32 wheat throw half of it to the villagers they meet (1.21.1: every villager throws to farmers).",
                "FARM WARNING: wheat moves to other villagers instead of to farmers, which changes bread and breeding setups.")
            .define("native_villager_wheat_sharing", true);
        NATIVE_VILLAGER_BED_CLAIMS = b.comment("Villagers never claim a bed someone sleeps in, and a bed a villager sleeps in keeps its claim.",
                "FARM WARNING: breeders count free beds the current game's way.")
            .define("native_villager_bed_claims", true);
        NATIVE_VILLAGER_BABY_DIMENSIONS = b.comment("Baby villagers are 0.49 x 0.98 with eyes at 0.63, as in the current game.",
                "FARM WARNING: baby-sorting gaps built for the 0.3-wide 1.21.1 baby may stop letting babies through. Also needs native_undead.native_baby_dimensions (one switch family).")
            .define("native_villager_baby_dimensions", true);
        NATIVE_VILLAGER_FOLLOW_RANGE = b.comment("Villagers have the default follow range (16) and a required path length of 48, as in the current game. Also needs animals.native_follow_ranges (one switch family).")
            .define("native_villager_follow_range", true);
        NATIVE_VILLAGER_SNEAK_TRADE = b.comment("Sneaking players can trade with villagers.")
            .define("native_villager_sneak_trade", true);
        NATIVE_VILLAGER_BREEDING_SPAWN = b.comment("Bred baby villagers skip the spawn roll (no follow-range bonus, never left-handed), as in the current game.")
            .define("native_villager_breeding_spawn", true);
        NATIVE_VILLAGER_LOOT_FLAG = b.comment("Villagers keep their saved CanPickUpLoot flag, and a villager that may not pick up loot does not walk to items.")
            .define("native_villager_loot_flag", true);
        NATIVE_VILLAGER_DATA = b.comment("Villager data hooks of the current game: the villager_picks_up item tag, the baby and unemployed hero gift loot",
                "tables, NBT loading that resets missing keys, and the villager/variant spawn egg component.")
            .define("native_villager_data", true);
        NATIVE_RAID_SPAWN_POSITION = b.comment("Raid waves spawn where the current game spawns them: about 98 blocks away shrinking to 8 as the countdown runs,",
                "searched in 8 steps around the village from the raid's own random, and the raid gives up after 6 failed attempts.",
                "FARM WARNING: raid farm spawn platforms and the chunks that must be loaded differ from 1.21.1.")
            .define("native_raid_spawn_position", true);
        NATIVE_RAID_BANNER_PICKUP = b.comment("Raiders look for a dropped ominous banner within their follow range, only walk to one they can reach, and keep",
                "going until they pick it up.")
            .define("native_raid_banner_pickup", true);
        NATIVE_OMINOUS_ITEMS = b.comment("The ominous banner has the plain name and Uncommon rarity, and the ominous bottle is Uncommon, as in the current game.",
                "Banners made by 1.21.1 still count everywhere; the bottle's rarity is read at startup.")
            .define("native_ominous_items", true);
        NATIVE_WANDERING_TRADER_SPAWN = b.comment("Wandering traders and their llamas look for spawn spots on the motion-blocking heightmap, and the spawner saves",
                "its delay and chance as soon as it changes them.")
            .define("native_wandering_trader_spawn", true);
        NATIVE_TRADER_LLAMA_TARGETS = b.comment("Trader llamas spit at zombies (not zombified piglins) and illagers.")
            .define("native_trader_llama_targets", true);
        NATIVE_TRADER_LLAMA_PERSISTENCE = b.comment("Bred and name-tagged trader llamas no longer despawn.")
            .define("native_trader_llama_persistence", true);
        NATIVE_GOLEM_STROLL_RNG = b.comment("Iron golem village strolls draw their random numbers in the current game's order. Also needs animals.native_mob_rng_sources (one switch family).")
            .define("native_golem_stroll_rng", true);
        b.pop();
        b.comment("Native blocks, redstone, fluids, farming and minecarts. On = exactly like the current game; off = 1.21.1 behaviour.")
            .push("native_blocks");
        NATIVE_RANDOM_TICK_RANGE = b.comment("Random ticks, snow and ice, and cauldron filling run in every entity-ticking chunk (the whole simulation distance,",
                "forced chunks, portal and pearl tickets), not only within 128 blocks of a player. Thunder stays near players.",
                "Nether portals only spawn zombified piglins near a player, never on Peaceful, and their mounts get a portal cooldown.",
                "FARM WARNING: crops, cane, bamboo, kelp, copper and other random-tick farms in forceloaded or far chunks start growing.")
            .define("native_random_tick_range", true);
        NATIVE_INSIDE_BLOCK_PATH = b.comment("Entities touch every block they pass through during a move (portals, fire, cobweb, berry bushes, tripwire,",
                "powder snow...), including when a piston pushes them, not only the blocks they end up in. Honey blocks slow a",
                "sliding entity to the native speed for this timing.",
                "FARM WARNING: fast item streams and mob drops now trigger blocks they fly through.")
            .define("native_inside_block_path", true);
        NATIVE_TRIPWIRE = b.comment("Tripwire counts the entity that crossed it even if it has moved on, and waits one tick after release before",
                "it can be pressed again.")
            .define("native_tripwire", true);
        NATIVE_TRIPWIRE_HOOK = b.comment("A tripwire hook stops updating when its own hook was removed during the update (closes the string and hook",
                "duplication), and only re-sets string and hooks along the line.",
                "FARM WARNING: tripwire-hook and string duplicators stop working.")
            .define("native_tripwire_hook", true);
        NATIVE_PISTON_DESTROY_ORDER = b.comment("Blocks a piston breaks send their removal updates after the push has moved everything, not before.")
            .define("native_piston_destroy_order", true);
        NATIVE_COMPARATOR_UPDATE_ORDER = b.comment("A container change updates the comparators next to it in north, east, south, west order, through the",
                "normal update queue, and never comparators above or below.")
            .define("native_comparator_update_order", true);
        NATIVE_BLOCK_UPDATE_ORDER = b.comment("Native block-update order details: beds send no extra updates when placed, flowing fluids update",
                "neighbours before shapes, redstone torches send no removal updates when they toggle, jukeboxes update comparators",
                "when a finished disc is ejected, and scheduled ticks keep their order when a chunk is saved and reloaded.")
            .define("native_block_update_order", true);
        NATIVE_PLACE_ORDER = b.comment("A block placed with an item reacts (onPlace and its neighbour updates) during the placement, before the",
                "place sound, stats and advancement are handled, as in the current game. Place events still fire.")
            .define("native_place_order", true);
        NATIVE_NO_TOOL_BLOCKS = b.comment("Stone, weighted and blackstone pressure plates, iron and copper doors, brewing stand, ender chest, bell and",
                "lanterns drop without a pickaxe (and break faster without one).")
            .define("native_no_tool_blocks", true);
        NATIVE_BONEMEAL_TARGETS = b.comment("Bone meal is refused (and not used up) on plants that cannot grow: grass or fern with no room, sea pickles",
                "and seagrass that cannot spread, bamboo, dripleaf, fungus, vines, nylium, rooted dirt, azalea, mushrooms and grass",
                "at the build limit.")
            .define("native_bonemeal_targets", true);
        NATIVE_AZALEA_PATHFINDING = b.comment("Mobs path around azalea bushes instead of into them.")
            .define("native_azalea_pathfinding", true);
        NATIVE_MOVING_PISTON_SPAWN = b.comment("Mobs never spawn on a block that a piston is moving.")
            .define("native_moving_piston_spawn", true);
        NATIVE_BLOCK_SOUNDS = b.comment("The monster spawner uses its own block.spawner sounds, an arrow hitting amethyst plays only the chime, iron blocks, bars,",
                "doors, trapdoors and heavy pressure plates use the iron sound set, and note blocks on copper blocks play trumpets.")
            .define("native_block_sounds", true);
        NATIVE_MAP_COLORS = b.comment("Redstone lamps are orange and ripe wheat is yellow on maps.")
            .define("native_map_colors", true);
        NATIVE_SNOWY_SPREAD = b.comment("Grass and mycelium spreading under any #snow block (powder snow too) come out snowy.")
            .define("native_snowy_spread", true);
        NATIVE_BLOCK_INTERACT_LOOT = b.comment("Sweet berry, glow berry, honeycomb and carved-pumpkin seed drops come from the harvest/ and carve/ loot",
                "tables (datapack-editable), as in the current game.")
            .define("native_block_interact_loot", true);
        NATIVE_RNG_ORDER = b.comment("Random calls in the current game's order and from the same sources (berry bush, bamboo, cocoa, furnace XP,",
                "hopper container entities, turtle eggs, fire burning TNT, empty chiseled bookshelf slots), and drop offsets",
                "(composter, jukebox) with no random height.")
            .define("native_rng_order", true);
        NATIVE_BUBBLE_COLUMN_POSTPROCESS = b.comment("Bubble columns over generated magma blocks and soul sand form when the chunk is generated.")
            .define("native_bubble_column_postprocess", true);
        NATIVE_BUBBLE_COLUMNS = b.comment("Bubble columns as in the current game: the strong push wherever the block above has no collision or fluid,",
                "flying players and stuck arrows are not moved, projectiles get the unclamped push, boats splash rarely.")
            .define("native_bubble_columns", true);
        NATIVE_FIRE_CONTACT = b.comment("Fire re-ignites a burning entity for 8 seconds, and players standing in fire build up extra burn time.")
            .define("native_fire_contact", true);
        NATIVE_DEFAULT_ROTATION = b.comment("Standing banners and signs and ceiling hanging signs default to rotation 8 (as /setblock places them).")
            .define("native_default_rotation", true);
        NATIVE_CONTAINER_LOCK = b.comment("A locked container's sound plays at the container for everyone nearby, and a locked double chest names itself.")
            .define("native_container_lock", true);
        NATIVE_BOOKSHELF_SLOTS = b.comment("Chiseled bookshelf slots are even thirds of the face.")
            .define("native_bookshelf_slots", true);
        NATIVE_COMMAND_BLOCK_PLACEMENT = b.comment("An impulse or repeating command block placed against power runs once.")
            .define("native_command_block_placement", true);
        NATIVE_VANILLA_QUIRKS = b.comment("Two vanilla bugs that NeoForge fixes and the current game still has: campfire smoke is tested at the hive",
                "position (MC-201374), and mirrored structures split double chests (MC-134110).")
            .define("native_vanilla_quirks", true);
        NATIVE_DRAGON_EGG = b.comment("The dragon egg only teleports onto a block, inside the build height.")
            .define("native_dragon_egg", true);
        NATIVE_EXPLOSION_XP = b.comment("Ores (and redstone ore, sculk) destroyed by an explosion a player caused drop their XP, as in the current game.")
            .define("native_explosion_xp", true);
        NATIVE_END_GATEWAY_PEARL = b.comment("An ender pearl leaves an end gateway at rest, facing south.")
            .define("native_end_gateway_pearl", true);
        NATIVE_FROSTED_ICE_END = b.comment("Frosted ice in the End only melts from block light (VanillaBackport's End sky light made it melt at once).")
            .define("native_frosted_ice_end", true);
        NATIVE_DAYLIGHT_DETECTOR = b.comment("Daylight detectors read the current game's sun-angle curve.")
            .define("native_daylight_detector", true);
        NATIVE_PORTAL_EXIT = b.comment("Entities leaving a nether portal at a right angle keep moving forward, and a portal delay of 0 teleports at once.")
            .define("native_portal_exit", true);
        NATIVE_DRIPSTONE_GROWTH = b.comment("Pointed dripstone grows from any source-water block two above it (waterlogged blocks too).")
            .define("native_dripstone_growth", true);
        NATIVE_RAILS = b.comment("Powered and activator rails only pass power through powered rails, and detector rails keep their shape when a",
                "structure is rotated 180 degrees.")
            .define("native_rails", true);
        NATIVE_SLIME_SNEAK = b.comment("Sneaking onto a slime block deals no fall damage.")
            .define("native_slime_sneak", true);
        NATIVE_BEACON_VALIDATION = b.comment("Beacons refuse effect pairs their pyramid does not allow.")
            .define("native_beacon_validation", true);
        NATIVE_BEACON_SHIFT_CLICK = b.comment("Shift-clicking into a beacon only fills the payment slot with a single payment item; a larger stack moves",
                "between inventory and hotbar (NeoForge put one item of any stack into the slot).")
            .define("native_beacon_shift_click", true);
        NATIVE_SECTION_FLUID_COUNTS = b.comment("Chunk sections count only random-ticking fluids (lava) as random-ticking fluids: placed water no longer",
                "pulls a section into the random-tick pass (which shifted the positions picked in other sections), and fluids are",
                "no longer counted twice as blocks when a chunk loads, so a section emptied of water reports empty again.")
            .define("native_section_fluid_counts", true);
        NATIVE_TRIAL_SPAWNER = b.comment("A spawn egg retypes a trial spawner for good, and turning spawning off keeps its tracked mobs.")
            .define("native_trial_spawner", true);
        NATIVE_FLUID_SOUNDS = b.comment("Water and lava ambient sounds play on the ambient volume slider (client).")
            .define("native_fluid_sounds", true);
        NATIVE_BLOCK_DETAILS = b.comment("Small native block details: vine/kelp heads turn into body on support updates, light blocks always carry their",
                "level, vault loot sees the key, sculk sensors ignore frequency-0 events, minecart mounting returns PASS,",
                "composter particle box, block-entity NBT defaults, pick-block on a decorated pot gives the pot without its",
                "contents, sculk charge more than 1024 blocks from its catalyst is dropped, and candle flames sit on exact pixels.")
            .define("native_block_details", true);
        NATIVE_MINECART_RIDER_PUSH = b.comment("A minecart rider's movement keys push the cart from rest (0.001 per tick), not the rider's own motion.")
            .define("native_minecart_rider_push", true);
        NATIVE_FURNACE_MINECART = b.comment("Furnace minecarts: only refuelling re-aims them, and their push keeps its length and direction along the track.")
            .define("native_furnace_minecart", true);
        NATIVE_VEHICLE_EXPLOSIONS = b.comment("With mobGriefing off, mob explosions do not damage minecarts and boats.")
            .define("native_vehicle_explosions", true);
        NATIVE_MINECART_PHYSICS = b.comment("Minecart physics details: a rider's projectiles get at most 0.4 per axis of the cart's motion, off-rail carts",
                "step on blocks twice per tick, and the double-precision speed caps.")
            .define("native_minecart_physics", true);
        NATIVE_TNT_MINECART = b.comment("TNT minecart explosions are credited to whoever lit them, and non-burning projectiles do not light them.")
            .define("native_tnt_minecart", true);
        NATIVE_MINECART_DETAILS = b.comment("Minecarts save FlippedRotation and HasTicked.")
            .define("native_minecart_details", true);
        b.pop();
        b.push("animals");
        NATIVE_SHEEP_GRAZING = b.comment("Sheep try to graze every 500 ticks on average (lambs 25), as in the current game (adjustedTickDelay).")
            .define("native_sheep_grazing", true);
        NATIVE_BEE_FORAGING = b.comment("Bee foraging and hive travel as in the current game: 600-tick known-flower return, 48-block range, 2400-tick travel limit,", "reachable-flower search over #bee_attractive, glow berries count toward the crop cap, paths beside fire, any rain sends bees home, leads drop at the hive.")
            .define("native_bee_foraging", true);
        NATIVE_BEE_FLOWER_EFFECTS = b.comment("Feeding a bee a wither rose or an open eyeblossom uses it up and gives Wither or Poison instead of breeding.")
            .define("native_bee_flower_effects", true);
        NATIVE_BEEHIVE_EXPLOSION_ANGER = b.comment("Explosions that hit a beehive or bee nest anger the nearby bees.")
            .define("native_beehive_explosion_anger", true);
        NATIVE_FLYING_DRAG = b.comment("Bees and parrots on the ground keep the air drag 0.91 vertically, as in the current game.")
            .define("native_flying_drag", true);
        NATIVE_WORLDGEN_NEST_SHUFFLE = b.comment("Natural bee nests pick their side from the world-generation random (seeded).")
            .define("native_worldgen_nest_shuffle", true);
        NATIVE_FOLLOW_RANGES = b.comment("Bee, allay, llama and trader llama follow range 16 with the current game's required path length (48/48/40/40).")
            .define("native_follow_ranges", true);
        NATIVE_SADDLE_DROP = b.comment("Saddled pigs and striders drop their saddle only when doMobLoot is on.")
            .define("native_saddle_drop", true);
        NATIVE_MOOSHROOM_STEW = b.comment("Only adult brown mooshrooms take stew flowers; other flowers fall through to the normal interaction.")
            .define("native_mooshroom_stew", true);
        NATIVE_RABBIT_HOPS = b.comment("Rabbit jumps as in the current game: strolling rabbits hop up blocks, standing jumps have lift, 15-tick jumps.")
            .define("native_rabbit_hops", true);
        NATIVE_ANIMAL_DISMOUNT = b.comment("Riders leaving any animal are placed on free floor beside it, as for pigs.")
            .define("native_animal_dismount", true);
        NATIVE_GIFT_LOOT = b.comment("Turtle scutes and armadillo brushing drop from the gameplay/turtle_grow and brush/armadillo loot tables (turtle scute at Y+0).")
            .define("native_gift_loot", true);
        NATIVE_ARMADILLO_SHEDDING = b.comment("Armadillo shedding follows doMobLoot, counts down for babies too, and drops from gameplay/armadillo_shed.")
            .define("native_armadillo_shedding", true);
        NATIVE_SHEARING_LOOT = b.comment("Sheep and mooshroom shearing and beehive honeycomb drop from the current game's shearing/harvest loot tables.")
            .define("native_shearing_loot", true);
        NATIVE_SHEEP_LOOT = b.comment("Sheep death loot uses the current game's table structure (entities/sheep wraps the colour wool tables).")
            .define("native_sheep_loot", true);
        NATIVE_BAT_SPAWNING = b.comment("Bats spawn below the world surface on #bats_spawnable_on, with no Halloween bonus.")
            .define("native_bat_spawning", true);
        NATIVE_MOB_DATA = b.comment("Mob data hooks of the current game: turtle home fallback, frogspawn and collar-dye/panda-food/allay tags, untaming without", "an owner, ordered-to-sit pets, fox trust reload, anger NBT keys, and the goat-in-any-boat advancement.")
            .define("native_mob_data", true);
        NATIVE_MOB_RNG_SOURCES = b.comment("Water-animal XP, axolotl play-dead and squid movement draw from the current game's random sources.")
            .define("native_mob_rng_sources", true);
        NATIVE_WATER_CREATURE_BABIES = b.comment("Squid, glow squid and dolphins can be babies (5%/5%/10% of spawn groups), as in the current game.")
            .define("native_water_creature_babies", true);
        NATIVE_SALMON_SIZES = b.comment("Salmon come in small, medium and large sizes.")
            .define("native_salmon_sizes", true);
        NATIVE_DOLPHIN_AI = b.comment("Dolphin AI of the current game: follow moving boats and ridden nautiluses, air search, item-play MOVE flag, boarding cooldown.")
            .define("native_dolphin_ai", true);
        NATIVE_SQUID_SWIM = b.comment("Squid set their swim velocity once per stroke and let it decay, so pushes carry over.")
            .define("native_squid_swim", true);
        NATIVE_BUCKET_DROPS_LEASH = b.comment("Bucketing a leashed mob drops the lead.")
            .define("native_bucket_drops_leash", true);
        NATIVE_BUCKET_RELEASE_ORDER = b.comment("A released bucket mob loads its bucket data before it makes its ambient sound.")
            .define("native_bucket_release_order", true);
        NATIVE_NEUTRAL_ANGER = b.comment("Neutral-mob anger as in the current game: game-time deadline, refreshed while fighting, creative/spectator/peaceful forgiveness.")
            .define("native_neutral_anger", true);
        NATIVE_PET_ALLIANCE = b.comment("Pets are allies of their owner both ways (sweeps skip them), allays of their liked player, and a pet's own team wins.")
            .define("native_pet_alliance", true);
        NATIVE_PET_OWNER_LOOKUP = b.comment("Pet owners are found in any dimension (death messages), and sitting pets ignore owners in other dimensions.")
            .define("native_pet_owner_lookup", true);
        NATIVE_FOX_POUNCE = b.comment("Fox crouch depth 5 before pouncing and the current game's pounce pitch.")
            .define("native_fox_pounce", true);
        NATIVE_POLAR_BEAR_CUBS = b.comment("Polar bear cubs do not hunt foxes.")
            .define("native_polar_bear_cubs", true);
        NATIVE_PARROT_IMITATIONS = b.comment("Parrots imitate the creaking, parched, camel husk, zombie nautilus and zombie horse with their own sounds; happy ghast is silent.")
            .define("native_parrot_imitations", true);
        NATIVE_MOUNT_FALL_DAMAGE = b.comment("Riders of horses, camels and llamas take their own fall damage.")
            .define("native_mount_fall_damage", true);
        NATIVE_SKELETON_HORSE = b.comment("Skeleton horses never panic, persistent trap horses stay, and skeleton foals never grow up.")
            .define("native_skeleton_horse", true);
        NATIVE_GOAT_RAM_GRIEFING = b.comment("Goats ram armour stands only while mobGriefing is on.")
            .define("native_goat_ram_griefing", true);
        NATIVE_GOAT_HORNS = b.comment("Kid goats keep their horn flags and can't drop horns; every goat uses the normal horn-break sound.")
            .define("native_goat_horns", true);
        NATIVE_STRIDER_WARMTH = b.comment("A strider riding a warm strider is warm.")
            .define("native_strider_warmth", true);
        NATIVE_HORSE_ARMOR_SOUND = b.comment("Equipping horse armour plays entity.horse.armor.")
            .define("native_horse_armor_sound", true);
        b.pop();
        b.comment("Native player, item, combat and effect mechanics (vanilla-player slice). On = exactly like the current game; off = 1.21.1 behaviour.")
            .push("native_player");
        NATIVE_ITEM_RESTING_BLOCK_EFFECTS = b.comment("Item entities resting on the ground apply inside-block effects every tick (cactus and fire destroy them about 4x faster).", "FARM WARNING: changes farm rates or outputs.")
            .define("native_item_resting_block_effects", true);
        NATIVE_ITEM_EXPLOSION_RULES = b.comment("Wind charges never push items; with mobGriefing off, block-keeping explosions leave items alone.", "FARM WARNING: changes farm rates or outputs.")
            .define("native_item_explosion_rules", true);
        NATIVE_ITEM_LAVA_SOUND = b.comment("Items burning in lava sizzle only every 10th tick or when destroyed; silent entities make no burn sound.")
            .define("native_item_lava_sound", true);
        NATIVE_PICKUP_STAT = b.comment("The picked_up statistic and the take animation count the whole stack even when only part of it fits (vanilla behaviour NeoForge changed).")
            .define("native_pickup_stat", true);
        NATIVE_XP_ORB_FOLLOW = b.comment("Experience orbs look for the nearest player every tick (1.21.1: every 20 ticks).", "FARM WARNING: changes farm rates or outputs.")
            .define("native_xp_orb_follow", true);
        NATIVE_XP_ORB_PHYSICS = b.comment("Experience orb movement, landing bounce, unstuck rule and spawn spread as in the current game (bottle o' enchanting orbs leave the face that was hit).", "FARM WARNING: changes farm rates or outputs.")
            .define("native_xp_orb_physics", true);
        NATIVE_KILL_CREDIT = b.comment("Only tamed wolves give their owner kill credit; the credit (and an offline owner) is kept by UUID and saved with the mob.", "FARM WARNING: changes farm rates or outputs.")
            .define("native_kill_credit", true);
        NATIVE_SPAWNER_XP = b.comment("A spawner mined with Silk Touch still drops its 15-43 XP (the fix NeoForge applies is undone).")
            .define("native_spawner_xp", true);
        NATIVE_FALL_DAMAGE = b.comment("Fall damage floor(distance + 1e-6 - safe) with the landing tick counted; landing particles and the stalagmite +2.5 as in the current game.", "FARM WARNING: changes farm rates or outputs.")
            .define("native_fall_damage", true);
        NATIVE_SLIME_SNEAK_LANDING = b.comment("Alias of native_blocks.native_slime_sneak (one implementation); false here also turns that off.")
            .define("native_slime_sneak_landing", true);
        NATIVE_JUMP_VELOCITY = b.comment("A jump keeps a higher upward speed than the jump power (holding jump on slime, rising bouncers).")
            .define("native_jump_velocity", true);
        NATIVE_GLIDE_CLIMBABLE = b.comment("Gliding into ladders or scaffolding stops the glide; vines (#can_glide_through) are not climbable while gliding.")
            .define("native_glide_climbable", true);
        NATIVE_SPRINT_RULES = b.comment("Client sprint start and stop rules (mid-air double tap, blindness and hunger stop a sprint, shallow water while flying).")
            .define("native_sprint_rules", true);
        NATIVE_PLAYER_IMPULSE_CONTEXT = b.comment("Player wind-charge and mace fall protection: landing above the impact clears it, other explosions keep it, and no 'moved wrongly' check during the grace time.")
            .define("native_player_impulse_context", true);
        NATIVE_RIPTIDE_PASSENGER = b.comment("Riptide does nothing while riding.")
            .define("native_riptide_passenger", true);
        NATIVE_VELOCITY_CUTOFF = b.comment("A player's slow horizontal motion is cut by speed (< 0.003), not per axis.")
            .define("native_velocity_cutoff", true);
        NATIVE_MOVE_DETAILS = b.comment("Entity movement details: the fall-reset check looks 8 blocks ahead, tiny moves are applied, pistons ignore cobweb slowdown.")
            .define("native_move_details", true);
        NATIVE_FLIGHT_TOGGLE = b.comment("Creative flight cannot be toggled while riding a vehicle that cannot jump (client).")
            .define("native_flight_toggle", true);
        NATIVE_POWDER_SNOW_CLIMB = b.comment("Climbing powder snow with leather boots checks 'was in powder snow last tick'.")
            .define("native_powder_snow_climb", true);
        NATIVE_POSE_PRIORITY = b.comment("Swimming wins over gliding for the player pose; swimming starts only with water in the feet block.")
            .define("native_pose_priority", true);
        NATIVE_SWEEP_ATTACK = b.comment("Sweep attacks while walking (2.5 x speed gate), hurt-then-push, effects only on a successful hit, fixed 3-block reach.", "FARM WARNING: changes farm rates or outputs.")
            .define("native_sweep_attack", true);
        NATIVE_DEFLECT_COOLDOWN = b.comment("Hitting a projectile back resets the attack cooldown.")
            .define("native_deflect_cooldown", true);
        NATIVE_ATTACK_REACH = b.comment("The server accepts melee hits up to range + 3 (1.21.1: < range + 1).")
            .define("native_attack_reach", true);
        NATIVE_HURT_TRIGGER_VALUES = b.comment("entity_hurt_player / player_hurt_entity see the damage after the shield and before armour, as dealt and taken.")
            .define("native_hurt_trigger_values", true);
        NATIVE_THORNS_SOUND = b.comment("Thorns plays the hurt sound plus thorns.hit for every entity.")
            .define("native_thorns_sound", true);
        NATIVE_SHIELD_BREAK_SOUND = b.comment("A breaking shield plays only the shield break sound.")
            .define("native_shield_break_sound", true);
        NATIVE_GOAT_RAM_BLOCK = b.comment("A blocked goat ram runs the shield logic a second time, as in the current game.")
            .define("native_goat_ram_block", true);
        NATIVE_CROSSBOW_LOADING = b.comment("A crossbow loads the moment the charge is full, without letting go.")
            .define("native_crossbow_loading", true);
        NATIVE_HOE_FACE = b.comment("A hoe does not till grass, dirt, coarse dirt or paths from the bottom face.")
            .define("native_hoe_face", true);
        NATIVE_ARROW_FLIGHT = b.comment("Arrow and trident flight as in the current game: block effects along the path and while stuck, nearest target first, world-border bounce, rest point.")
            .define("native_arrow_flight", true);
        NATIVE_TRIDENT_RETURN = b.comment("A trident bouncing off an entity is deflected (turned 170-190 degrees) as in the current game.")
            .define("native_trident_return", true);
        NATIVE_SHEARS_STAT = b.comment("Every block broken with shears counts toward 'times used'.")
            .define("native_shears_stat", true);
        NATIVE_SPECTRAL_TRAIL = b.comment("Spectral arrows leave the white effect particle (client).")
            .define("native_spectral_trail", true);
        NATIVE_THROWABLE_TICK = b.comment("Snowballs, eggs, pearls, potions and XP bottles apply gravity and drag before moving and hit at the impact point (pearls land 1-2 blocks shorter).")
            .define("native_throwable_tick", true);
        NATIVE_BUCKET_SNEAK = b.comment("Sneaking with a filled bucket places the fluid beside the clicked block instead of waterlogging or replacing it.")
            .define("native_bucket_sneak", true);
        NATIVE_FIREWORK_GLIDING = b.comment("Using a firework on a block while gliding boosts instead of planting it.")
            .define("native_firework_gliding", true);
        NATIVE_END_PORTAL_INTERIOR = b.comment("Completing an end portal breaks (with drops) what was inside the frame.")
            .define("native_end_portal_interior", true);
        NATIVE_MAP_PUMPKIN = b.comment("Players wearing a carved pumpkin (#map_invisibility_equipment) are hidden from other players' maps.")
            .define("native_map_pumpkin", true);
        NATIVE_CONSUME_GAME_EVENTS = b.comment("Milk and ominous bottles emit the drink vibration; honey emits drink instead of eat.")
            .define("native_consume_game_events", true);
        NATIVE_FISHING_HOOK_TARGETS = b.comment("Bobbers bounce off breezes and let go of dying or spectating entities.")
            .define("native_fishing_hook_targets", true);
        NATIVE_SEAGRASS_BONEMEAL = b.comment("Bone meal is refused on seagrass without water above it.")
            .define("native_seagrass_bonemeal", true);
        NATIVE_PLACEMENT_CONTEXT = b.comment("Scaffolding and powder snow can be placed into a space with mobs or items.")
            .define("native_placement_context", true);
        NATIVE_NAMED_HANGING_ENTITIES = b.comment("Renamed item frames and paintings keep the name when placed.")
            .define("native_named_hanging_entities", true);
        NATIVE_MOB_BUCKET_SOUND = b.comment("Alias of animals.native_bucket_release_order (one implementation: data first, then the one ambient sound); false here also turns that off.")
            .define("native_mob_bucket_sound", true);
        NATIVE_FIREWORK_DISPENSE = b.comment("Dispensed fireworks start centred on the dispenser face.", "FARM WARNING: changes farm rates or outputs.")
            .define("native_firework_dispense", true);
        NATIVE_MAP_DECORATIONS = b.comment("Nether map markers spin with game time; explorer-map markers off the map are clamped to the edge.")
            .define("native_map_decorations", true);
        NATIVE_VANISHING_ARMOR_STAND = b.comment("Curse of Vanishing items on a broken armor stand are destroyed.")
            .define("native_vanishing_armor_stand", true);
        NATIVE_EQUIP_LOCATION_EFFECTS = b.comment("Location-based enchantment effects run once per equipped item and per slot (Soul Speed, Frost Walker), and stop when the item breaks.")
            .define("native_equip_location_effects", true);
        NATIVE_OWNERLESS_TRIDENT = b.comment("A trident with no owner still runs its attacker-side post-attack enchantments (Channeling).")
            .define("native_ownerless_trident", true);
        NATIVE_UNBREAKING_APPROX = b.comment("Unbreaking uses the current game's normal approximation for very large damage amounts.")
            .define("native_unbreaking_approx", true);
        NATIVE_ENCHANT_SCREEN = b.comment("Enchanting table slots with a cost but no enchantment are drawn enabled with no tooltip (client).")
            .define("native_enchant_screen", true);
        NATIVE_STEW_DURATIONS = b.comment("Suspicious stew durations of allium, azure bluet, tulips, oxeye daisy, cornflower, wither rose and lily of the valley.")
            .define("native_stew_durations", true);
        NATIVE_SPLASH_POTIONS = b.comment("Splash potions measure range box-to-box from the impact point.")
            .define("native_splash_potions", true);
        NATIVE_POTION_DURATION_SCALE = b.comment("Tipped arrows and lingering clouds scale custom effects too (potion_duration_scale); infinite effects stay infinite; a cloud without Duration lasts forever.")
            .define("native_potion_duration_scale", true);
        NATIVE_EFFECT_EXPIRY = b.comment("When absorption runs out, the other effects still tick that tick.")
            .define("native_effect_expiry", true);
        NATIVE_WEAVING_CENTRE = b.comment("Weaving cobwebs centre on the mob's feet block.")
            .define("native_weaving_centre", true);
        NATIVE_FOOD_EFFECT_ROLLS = b.comment("Foods roll their effects once per food (random-call order).")
            .define("native_food_effect_rolls", true);
        NATIVE_ANVIL = b.comment("The anvil keeps the second item on a rename-only take and shows no cost when nothing would change.")
            .define("native_anvil", true);
        NATIVE_CHORUS_TELEPORT = b.comment("Chorus fruit picks a continuous height in [-8, +8) and resets the fall context only after a successful teleport.")
            .define("native_chorus_teleport", true);
        NATIVE_OMINOUS_BOTTLE_FOOD = b.comment("Ominous bottles have no food component (foxes no longer drink them). Applied at startup.", "FARM WARNING: changes farm rates or outputs.")
            .define("native_ominous_bottle_food", true);
        NATIVE_ELYTRA_RNG = b.comment("The elytra durability tick draws the native random slot pick.")
            .define("native_elytra_rng", true);
        NATIVE_RARITY = b.comment("Item rarities (name colours) as in the current game. Applied at startup.")
            .define("native_rarity", true);
        NATIVE_RECIPE_BOOK_SPECIALS = b.comment("Shulker box dyeing, armour dyeing, tipped arrows, suspicious stews and map cloning are normal recipe-book recipes. Applied when a world loads.")
            .define("native_recipe_book_specials", true);
        NATIVE_CTRL_Q = b.comment("Ctrl+Q on a crafting result keeps crafting and throwing while the grid allows.")
            .define("native_ctrl_q", true);
        NATIVE_ENTITY_PICK = b.comment("Survival pick-block on an entity (boat, minecart, item frame...) selects the matching item from the inventory (client).")
            .define("native_entity_pick", true);
        NATIVE_CREATIVE_DROP = b.comment("The server accepts a burst of 74 creative item drops (1.21.1: 10).")
            .define("native_creative_drop", true);
        NATIVE_RECIPE_BOOK_PLACEMENT = b.comment("Recipe-book auto-fill also moves stacks with non-default components.")
            .define("native_recipe_book_placement", true);
        NATIVE_STONECUTTER_ORDER = b.comment("Stonecutter buttons in recipe id order.")
            .define("native_stonecutter_order", true);
        NATIVE_PLAYER_DATA = b.comment("Native data for player content: Soul Speed's efficiency gate and tag-based tool, dye and book recipes and unlocks. Applied when a world loads.")
            .define("native_player_data", true);
        NATIVE_PLAYER_FIXES = b.comment("Small engine fixes from the current game: XP level saturation, NaN damage, Health 5 for items and orbs loaded without one, item entity names, block-entity data ids, honey and mud stats, brush loot tool, knockback random source.")
            .define("native_player_fixes", true);
        b.pop();
        b.comment("Native server, chunk, game-rule, command and data systems. On = exactly like the current game; off = 1.21.1 behaviour.")
            .push("native_systems");
        NATIVE_NO_SPAWN_CHUNKS = b.comment("No spawn chunks: the area around the world spawn unloads like any other chunk once no player, forced chunk or",
                "portal ticket holds it, and the spawnChunkRadius rule has no effect.",
                "FARM WARNING: iron farms, raid farms, item sorters and redstone clocks that relied on spawn chunks stop when nobody is near.")
            .define("native_no_spawn_chunks", true);
        NATIVE_DIMENSION_ACTIVITY = b.comment("A dimension stays active (entities and block entities tick) while any player, forced-chunk, portal or ender-pearl",
                "ticket is in it, and its empty timer only runs while the game runs normally.",
                "FARM WARNING: portal-fed and pearl-loaded farms in an otherwise empty dimension keep running (1.21.1 froze them after 15 s).")
            .define("native_dimension_activity", true);
        NATIVE_PERSISTENT_PORTAL_TICKETS = b.comment("Portal chunk tickets are saved with the world and resume with their remaining time after a restart; their countdown",
                "pauses while the chunk is not loaded.",
                "FARM WARNING: portal chunk loaders survive restarts.")
            .define("native_persistent_portal_tickets", true);
        NATIVE_FIRE_SPREAD_RADIUS = b.comment("The fire_spread_radius_around_player game rule (default 128, -1 = everywhere, 0 = never; doFireTick false still stops fire):",
                "fire only spreads and burns out, lava only ignites and lightning only places fire within that distance of a player.",
                "FARM WARNING: fire- and lava-based farms far from every player stop burning.")
            .define("native_fire_spread_radius", true);
        NATIVE_PAUSE_WHEN_EMPTY = b.comment("Dedicated servers read pause-when-empty-seconds from server.properties (default 60; 0 or less = never) and stop",
                "ticking every dimension that long after the last player leaves.",
                "FARM WARNING: nothing runs on an empty server, not even forced or portal-loaded chunks. Set the property to 0 to keep 1.21.1 behaviour.")
            .define("native_pause_when_empty", true);
        NATIVE_MANAGEMENT_SERVER = b.comment("Dedicated servers read the current game's management-server-* and status-heartbeat-interval properties and, when",
                "management-server-enabled=true (default false, as in the current game), run its JSON-RPC management API over a",
                "WebSocket (allowlist, bans, operators, players, server state and settings, game rules, push notifications).")
            .define("native_management_server", true);
        NATIVE_MOB_DIMENSIONS = b.comment("Bee (0.55 x 0.5) and rabbit (0.49 x 0.6, baby 0.24 x 0.4) hitboxes of the current game.",
                "FARM WARNING: bee and rabbit farms built around the old box sizes may let them through gaps or stop doing so.")
            .define("native_mob_dimensions", true);
        NATIVE_PVP_GAMERULE = b.comment("The pvp game rule (also in singleplayer and LAN); the server.properties pvp flag still applies too.")
            .define("native_pvp_gamerule", true);
        NATIVE_NETHER_PORTAL_GAMERULE = b.comment("The allow_entering_nether_using_portals game rule.")
            .define("native_nether_portal_gamerule", true);
        NATIVE_COMMAND_BLOCKS_GAMERULE = b.comment("The command_blocks_work game rule (default true) replaces the server.properties enable-command-block flag, and editing",
                "a command block while they are disabled still saves the command.")
            .define("native_command_blocks_gamerule", true);
        NATIVE_SPAWNER_BLOCKS_GAMERULE = b.comment("The spawner_blocks_work game rule: mob spawners, trial spawners and spawn-egg retyping.")
            .define("native_spawner_blocks_gamerule", true);
        NATIVE_PLAYER_MOVEMENT_GAMERULE = b.comment("The player_movement_check game rule (the moved-too-quickly check for all movement).")
            .define("native_player_movement_gamerule", true);
        NATIVE_PORTAL_CREATIVE_DELAY = b.comment("New worlds default players_nether_portal_creative_delay to 0, as in the current game.")
            .define("native_portal_creative_delay", true);
        NATIVE_SPAWN_INVULNERABILITY = b.comment("Join and respawn protection as in the current game: a player cannot be hurt, and their movement, use and",
                "interaction packets are ignored, until their client reports the level loaded (at most 60 ticks; clients",
                "without this mod time out), and from death until respawn. Replaces the fixed 60-tick protection and its",
                "PvP fall-damage exception. Ender pearl damage applies while changing dimension.")
            .define("native_spawn_invulnerability", true);
        NATIVE_RESPAWN_SEARCH = b.comment("World-spawn respawn search: spots with liquid are rejected, at most 1024 candidates, in every dimension.")
            .define("native_respawn_search", true);
        NATIVE_SERVER_PROPERTIES = b.comment("spawn-animals=false and spawn-npcs=false no longer delete loaded animals and villagers (the current game has no such keys).")
            .define("native_server_properties", true);
        NATIVE_ATTRIBUTES = b.comment("The tempt_range, camera_distance, name_tag_distance and below_name_distance attributes, read where the current game reads them.")
            .define("native_attributes", true);
        NATIVE_COMMANDS = b.comment("The current game's new commands: rotate, swing, stopwatch (and execute if stopwatch), version, dialog, fetchprofile,",
                "attribute ... base reset and datapack create.")
            .define("native_commands", true);
        NATIVE_TEAM_COLOR = b.comment("/team modify <team> color takes only the 16 colours, and color reset clears it as in the current game.")
            .define("native_team_color", true);
        NATIVE_SELECTOR_OPTIONS = b.comment("Entity selectors: team= matches any entity on a team (markers, displays, items...), and team= and type= follow the current",
                "game's combination rules (a positive value only first, a tag after a negated type, the same tag only once).")
            .define("native_selector_options", true);
        NATIVE_ITEM_ARGUMENT_VALIDATION = b.comment("Item arguments check their components when the command runs (arguments.item.malformed), not when it is parsed,",
                "so a bad item no longer stops a whole function from loading.")
            .define("native_item_argument_validation", true);
        NATIVE_ITEM_PREDICATE_ARGUMENT = b.comment("Item predicate arguments accept any data component after ~ as a presence test, e.g. *[minecraft:food~{}].")
            .define("native_item_predicate_argument", true);
        NATIVE_RESOLVED_COMMAND_TEXT = b.comment("Scoreboard and team names, prefixes, suffixes and fixed number formats resolve selector, score and nbt text when",
                "the command runs.")
            .define("native_resolved_command_text", true);
        NATIVE_PLAYSOUND_DIMENSION = b.comment("/playsound plays only to targets in the source's dimension and counts and names only the players who heard it.")
            .define("native_playsound_dimension", true);
        NATIVE_BAN_REASON = b.comment("A ban without a reason stores no reason and shows the translated default reason (kick screen, /ban, /ban-ip, /banlist).")
            .define("native_ban_reason", true);
        NATIVE_SPAWN_ROTATION = b.comment("/setworldspawn and /spawnpoint take a rotation (yaw and pitch); the world spawn can be in any dimension.")
            .define("native_spawn_rotation", true);
        NATIVE_SCHEDULE_MACRO = b.comment("/schedule refuses macro functions, as in the current game.")
            .define("native_schedule_macro", true);
        NATIVE_GAMEMODE_DEFAULT = b.comment("/gamemode on the singleplayer host also changes the world's default game mode.")
            .define("native_gamemode_default", true);
        NATIVE_COMMAND_MESSAGES = b.comment("Command feedback messages and the spectate restriction of the current game; /op and /deop name each player, the",
                "difficulty and enchant errors use the display and custom names, /tick numbers ignore the server locale, and an empty",
                "quoted NBT path key is refused.")
            .define("native_command_messages", true);
        NATIVE_DIALOGS = b.comment("The data-driven dialog registry and the dialog command.")
            .define("native_dialogs", true);
        NATIVE_WORLDBORDER = b.comment("/worldborder times are game ticks (with s/d/t units) and the border moves on game time, as in the current game.")
            .define("native_worldborder", true);
        NATIVE_TIME = b.comment("World clocks, timelines and the current game's /time grammar (of, pause, resume, rate, query time).")
            .define("native_time", true);
        NATIVE_BLOCK_COMMANDS = b.comment("/fill, /setblock, /clone and /place: the strict mode and the current game's neighbour updates after placement.")
            .define("native_block_commands", true);
        NATIVE_TEXT_COMPONENTS = b.comment("Text components read click_event, hover_event and shadow_color, and component arguments are SNBT.")
            .define("native_text_components", true);
        NATIVE_SNBT = b.comment("The current game's SNBT grammar (mixed lists, hex/binary numbers, bool() and uuid(), escapes).")
            .define("native_snbt", true);
        NATIVE_COMPONENTS = b.comment("The current game's item data components (consumable, equippable, tooltip_display, ... and the entity-variant ones).")
            .define("native_components", true);
        NATIVE_ENTITY_TYPES = b.comment("Per-wood boat and chest boat entity types, splash_potion and lingering_potion, and the mannequin. Old boats and",
                "potions in saves are converted on load.")
            .define("native_entity_types", true);
        NATIVE_NBT_KEYS = b.comment("Entities and block entities read the current game's NBT keys (equipment, fall_distance, respawn, ...).")
            .define("native_nbt_keys", true);
        // @@core-init
        // @@command-init
        // @@time-init
        // @@text-init
        // @@component-init
        // @@entity-init
        // v-sweep systems
        NATIVE_HURT_BY_MOB_MEMORY = b.comment("A mob remembers who last hurt it across saves (last_hurt_by_mob), and the memory follows the attacker",
                "by UUID while it is unloaded, as in the current game (revenge targets and kill credit survive a reload).")
            .define("native_hurt_by_mob_memory", true);
        NATIVE_CONDUIT_TARGET = b.comment("A conduit keeps its target by UUID (saved even while unresolved) and drops a resolved target that is dead",
                "or out of range before attacking, as in the current game.")
            .define("native_conduit_target", true);
        NATIVE_STRUCTURE_BLOCK_STRICT = b.comment("Structure blocks save the strict flag; a strict structure block places with the current game's strict",
                "placement (known shape, no neighbour or shape updates).")
            .define("native_structure_block_strict", true);
        NATIVE_TRIAL_SPAWNER_CONFIGS = b.comment("The minecraft:trial_spawner datapack registry: trial spawner normal_config / ominous_config may name a",
                "registry entry, and the generated trial chambers use the registry entries (so datapacks can change them).")
            .define("native_trial_spawner_configs", true);
        NATIVE_BOAT_TYPE_COMPAT = b.comment("Compatibility for the per-wood boat and potion types: EntityType.BOAT / CHEST_BOAT / POTION (and VB's",
                "custom boat types) still find the per-wood entities in entity lookups and entity-type predicates.")
            .define("native_boat_type_compat", true);
        NATIVE_ITEM_SPAWN_COMPONENTS = b.comment("Entities made from items take the item's custom_data as their data compound; spawn-egg babies take the",
                "egg's components before they are added; the spawn egg's entity_place event is at the spawn position.")
            .define("native_item_spawn_components", true);
        NATIVE_BOUNCE_GAME_EVENT = b.comment("Bounces on slime blocks, beds and shelf mushrooms emit the current game's minecraft:bounce game event",
                "instead of hit_ground (hit_ground is ignored while sneaking; bounce is not).")
            .define("native_bounce_game_event", true);
        NATIVE_SENSOR_RANGES = b.comment("Every brain mob's sensors use its follow range, and the shared targeting conditions keep the range of the",
                "last mob whose sensor ticked, exactly as in the current game. Farm warning: mobs' sight ranges change.")
            .define("native_sensor_ranges", true);
        NATIVE_FLOAT_CONSTANTS = b.comment("Values the current game uses where this game's code differs: a mob following a path reaches its next node",
                "by the block-centre test (node + 0.5, strictly closer than its waypoint distance), also for mobs 1 block wide or more.")
            .define("native_float_constants", true);
        NATIVE_WALL_GATE_SUPPORT = b.comment("Walls and fence gates remain the supporting block for movement queries (getBlockPosBelowThatAffectsMyMovement),",
                "matching the current game instead of reading the block beneath them when yOffset > 0.5.")
            .define("native_wall_gate_support", true);
        b.pop();
        // v-sweep environment attributes
        b.push("sweep_env");
        NATIVE_ENVIRONMENT_ATTRIBUTES = b.comment("The current game's environment attributes: dimension types, biomes, timelines and weather drive sky light",
                "(and so monster spawning light and day/night checks), beds and respawn anchors, undead burning, bees, cats, creaking",
                "hearts, eyeblossoms, firefly bushes, turtle eggs, surface slimes, villager schedules, patrols, raids, piglin zombification,",
                "water evaporation, fast lava, fire burnout, snow golems, nether portal piglins, the daylight detector, environment loot",
                "conditions, and on the client the sky, sun, moon, stars, sunrise, clouds and fog colours. Datapack timelines,",
                "dimension-type and biome \"attributes\" then change these as in the current game. Farm warning: the day/night sky light",
                "follows the native keyframes, so mob farms, daylight detectors and bees run on slightly different times. Off: 1.21.1.")
            .define("native_environment_attributes", true);
        b.pop();
        // v-sweep mobs
        b.push("sweep_mobs");
        NATIVE_SHEAR_FLOW = b.comment("Shears and shears dispensers shear sheep, mooshrooms, snow golems and bogged the way the current game does: the mob",
                "drops its shearing loot once, with no second pass that re-creates the drops and draws extra random numbers (NeoForge's IShearable path).")
            .define("native_shear_flow", true);
        NATIVE_EXPLOSION_BLOCK_PARTICLES = b.comment("Explosions send the current game's block particles (poof and smoke for ordinary explosions, an enchantment's",
                "block_particles list, none for wind charges) to clients that have this mod.")
            .define("native_explosion_block_particles", true);
        NATIVE_COLLAR_DYE_COMPONENT = b.comment("Wolf and cat collars can be dyed with any item in the collar-dye tags that has a dye component, not only dye items.")
            .define("native_collar_dye_component", true);
        b.pop();
        b.push("residual_entity");
        NATIVE_PORTAL_COOLDOWNS = b.comment("Boats and minecarts wait 10 ticks, projectiles 2, before they can use a portal again (1.21.1: 300 for both). Farm warning: portal item lines move faster.")
            .define("native_portal_cooldowns", true);
        NATIVE_FIRE_IMMUNE_TICKS = b.comment("Entities that are not burning rest at 0 fire ticks (1.21.1: -1), so a lightning strike sets a mob on fire for one tick, not 8 seconds.")
            .define("native_fire_immune_ticks", true);
        NATIVE_MOUNT_EVENTS = b.comment("Loading, relogging, portal travel, conversions and jockey spawns put riders back on without the entity_mount game event and the started_riding trigger.")
            .define("native_mount_events", true);
        NATIVE_ENTITY_TELEPORT = b.comment("/tp of non-player entities sets the motion on absolute axes to 0 and takes the riders along across dimensions; spectators follow the", "entity they spectate through portals; vehicles with a player who has not seen the credits cannot leave the End; nothing can ride an entity that is not saved.")
            .define("native_entity_teleport", true);
        NATIVE_BOAT_PASSENGER_FLUIDS = b.comment("The part of a boat passenger above the boat touches water and lava (waterfalls, boats on lava), as in the current game.")
            .define("native_boat_passenger_fluids", true);
        NATIVE_FIRE_SOUNDS = b.comment("The fire extinguish fizz plays for silent entities too, and a water potion hisses when the target is burning now.")
            .define("native_fire_sounds", true);
        NATIVE_ROTATION_CLAMP = b.comment("Every pitch is wrapped and clamped to -90..90 degrees.")
            .define("native_rotation_clamp", true);
        NATIVE_VEHICLE_CLIENT_AUTHORITY = b.comment("A vehicle steered by a player is client-authoritative as in the current game: the server takes on-ground and fall damage from the", "client's move (clients with this mod send the on-ground flag in a vbparity:vehicle_on_ground payload; vanilla clients keep the 1.21.1 server simulation).")
            .define("native_vehicle_client_authority", true);
        NATIVE_BREATHING = b.comment("Air and drowning as in the current game: no random draws on land or for bubble particles on the server, and Water Breathing,", "Conduit Power, creative players and lava refill air. While on, NeoForge's LivingBreatheEvent and LivingDrownEvent are not fired.")
            .define("native_breathing", true);
        NATIVE_INPUT_ORDER = b.comment("Mobs decay their movement input before their AI runs, so they walk at the current game's speed (2% faster than 1.21.1). Farm warning.")
            .define("native_input_order", true);
        NATIVE_STEERED_NO_AI = b.comment("A mount steered by a player runs no AI on the server.")
            .define("native_steered_no_ai", true);
        NATIVE_EFFECT_PARTICLE_RNG = b.comment("Effect particles draw no random numbers on the server.")
            .define("native_effect_particle_rng", true);
        NATIVE_POOF_PARTICLES = b.comment("Death poof particles start ten times their velocity back, as in the current game (client).")
            .define("native_poof_particles", true);
        NATIVE_DISMOUNT_FREE_POSITION = b.comment("A rider whose vehicle is gone or stands in a portal is moved to the nearest free spot.")
            .define("native_dismount_free_position", true);
        NATIVE_EQUIPMENT_TICK = b.comment("A lodestone compass held or worn by a mob or armor stand loses its target when the lodestone is gone.")
            .define("native_equipment_tick", true);
        NATIVE_FEEDING_EAT_SOUND = b.comment("Feeding a frog plays its eat sound; goats and sniffers play it twice, as in the current game.")
            .define("native_feeding_eat_sound", true);
        NATIVE_MOUNT_ROTATION_SNAP = b.comment("A rider added to a horse, donkey, mule, camel or llama faces the mount's view direction at once.")
            .define("native_mount_rotation_snap", true);
        NATIVE_PROJECTILE_HIT_TEST = b.comment("Thrown and hurting projectiles stop at the real impact point, their hit margin grows from 0 to 0.3 over the first ticks, and they", "hit the world border.")
            .define("native_projectile_hit_test", true);
        NATIVE_PATH_BUDGET = b.comment("The path-finder budget follows the follow range (spawn bonus, zombie bonus, NBT, /attribute), with a 16-block minimum path length.")
            .define("native_path_budget", true);
        NATIVE_PATH_RECOMPUTE = b.comment("A block update next to a mob that cannot update its path (mid-jump) delays the recompute instead of deleting the path.")
            .define("native_path_recompute", true);
        NATIVE_BIG_MOB_PATHS = b.comment("Mobs wider than one block avoid diagonals past costly nodes and pay at most 4 next to danger, as in the current game.")
            .define("native_big_mob_paths", true);
        NATIVE_SWIM_PATHS = b.comment("Dolphins plan breaching nodes in the air just above water.")
            .define("native_swim_paths", true);
        NATIVE_MOVE_CONTROL_LIQUID = b.comment("A mob that jumped steers again as soon as it is in water or lava.")
            .define("native_move_control_liquid", true);
        NATIVE_NEIGHBOUR_PATH_TYPES = b.comment("A path node is a water border only next to water itself, not next to any waterlogged block (NeoForge's fluid hook). Farm warning.")
            .define("native_neighbour_path_types", true);
        NATIVE_WAYPOINT_ARRIVAL = b.comment("Mobs reach a path node at its centre (node + 0.5) as in the current game, and every water-bound mob uses the 0.5 vertical tolerance.")
            .define("native_waypoint_arrival", true);
        NATIVE_HOME_BIAS = b.comment("Restricted vanilla mobs (leashed mobs, wandering traders, elder guardians) bias random positions with fractional offsets; fleeing", "from the mob's own position picks a random direction; positions above the build limit are rejected.")
            .define("native_home_bias", true);
        NATIVE_TARGET_SEARCH_AREA = b.comment("Mobs look for non-player targets in a cube of their follow range and use their live follow range. Farm warning.")
            .define("native_target_search_area", true);
        NATIVE_VILLAGE_WALK_DOORS = b.comment("A zombie's navigation can open doors after its first village walk, as in the current game.")
            .define("native_village_walk_doors", true);
        NATIVE_PANIC_STOPS_PATH = b.comment("Vanilla brain mobs stop their current path when they start to panic.")
            .define("native_panic_stops_path", true);
        NATIVE_SWIM_STROLL_RESTRICTION = b.comment("Swimming brain mobs pick random swim targets inside their leash or home restriction.")
            .define("native_swim_stroll_restriction", true);
        NATIVE_TEMPTATION_MEMORY = b.comment("is_tempted is erased after a temptation (not saved as false), and a saved false no longer blocks temptation.")
            .define("native_temptation_memory", true);
        NATIVE_SENSOR_START_DELAY = b.comment("Every vanilla brain mob draws its sensors' start delays from its own random, as in the current game.")
            .define("native_sensor_start_delay", true);
        NATIVE_VILLAGER_BRAIN_REFRESH = b.comment("A villager's brain refresh (profession change, growing up) keeps only saved memories and restarts its sensors.")
            .define("native_villager_brain_refresh", true);
        NATIVE_RESPAWN_KEEPS_MODIFIERS = b.comment("Permanent attribute modifiers are kept when a player leaves the End through the exit portal.")
            .define("native_respawn_keeps_modifiers", true);
        NATIVE_PASSENGER_ON_GROUND = b.comment("A player riding anything is never on the ground (no sweep attacks from a mount or boat).")
            .define("native_passenger_on_ground", true);
        b.pop();
        b.push("native_client_changes");
        NATIVE_BREATH_BAR = b.comment("The breath bar shows empty and popping bubbles and plays the bubble-pop warning, as in the current game.")
            .define("native_breath_bar", true);
        NATIVE_SOUND_DATA = b.comment("Current-game sound volumes, hearing ranges and subtitles for vanilla sounds (built-in resource pack).")
            .define("native_sound_data", true);
        NATIVE_MUSIC = b.comment("The current game's music: ten newer tracks and the re-weighted menu and biome playlists (built-in resource pack).")
            .define("native_music", true);
        NATIVE_FOG = b.comment("Current-game fog: atmospheric haze, rain fog, linear fog ramps, fixed Nether and boss fog distances.")
            .define("native_fog", true);
        NATIVE_LIGHTMAP = b.comment("Current-game lightmap colours (warmer block light, pure white full light, Nether ambient tint).")
            .define("native_lightmap", true);
        NATIVE_BLOCK_MODELS = b.comment("Current-game block and item models (solid torches, redstone torch heads, repeaters, tripwire, honey in hive items...).")
            .define("native_block_models", true);
        NATIVE_TEXTURES = b.comment("Current-game retextures of vanilla blocks, items, entities and screens (built-in resource pack).")
            .define("native_textures", true);
        NATIVE_BABY_MODELS = b.comment("Dedicated baby models, textures and baby horse sounds for the mobs the current game redesigned.")
            .define("native_baby_models", true);
        NATIVE_MOB_MODELS = b.comment("Current-game adult mob models and their textures (rabbit, magma cube, pig saddle and the rest).")
            .define("native_mob_models", true);
        NATIVE_INACTIVITY_FPS = b.comment("Lower the frame rate while minimised or idle, as the current game's default 'AFK' inactivity limit does.")
            .define("native_inactivity_fps", true);
        NATIVE_CURSOR_SHAPES = b.comment("The mouse cursor changes shape over buttons and text fields, as in the current game.")
            .define("native_cursor_shapes", true);
        NATIVE_BORDERLESS_FULLSCREEN = b.comment("Fullscreen is borderless (not exclusive), the current game's default.")
            .define("native_borderless_fullscreen", true);
        NATIVE_BORDER_VIGNETTE = b.comment("World-border warning vignette blends its colour and uses the current game's moving-border reach.")
            .define("native_border_vignette", true);
        NATIVE_LANG = b.comment("Current-game wording for vanilla text (built-in resource pack).")
            .define("native_lang", true);
        NATIVE_BAKED_BEDS_SIGNS = b.comment("Beds and signs are drawn as block models with smooth lighting, as in the current game.")
            .define("native_baked_beds_signs", true);
        NATIVE_ITEM_MODEL_DEFINITIONS = b.comment("Resource packs made for the current game work: item definitions (assets/<namespace>/items/*.json with model,",
                "condition, select, range_dispatch, composite, special and bundle models, tints and transformations) decide an item's look",
                "where one exists, and equipment assets (assets/<namespace>/equipment/*.json) dress armour, elytra, horse, wolf and llama",
                "armour and happy ghast harnesses. Items and equipment without them keep the 1.21.1 models and textures (client).")
            .define("native_item_model_definitions", true);
        NATIVE_GRAPHICS_OPTIONS = b.comment("Current-game options and option screens: graphics preset, cutout leaves, vignette, weather radius,",
                "inactivity FPS limit, cursor changes, exclusive fullscreen, toggle attack/use, sprint window, invert mouse X,",
                "high-contrast block outline, with the current game's rows and section headers.")
            .define("native_graphics_options", true);
        NATIVE_CHUNK_FADE = b.comment("Chunk sections fade in from the fog colour when they first appear (the current game's \"Chunk Fade\" option).")
            .define("native_chunk_fade", true);
        NATIVE_TEXTURE_FILTERING = b.comment("Terrain textures are sampled like the current game (anti-aliased texel edges; RGSS and anisotropic filtering options).")
            .define("native_texture_filtering", true);
        NATIVE_PROFILE_HEAD = b.comment("/fetchprofile shows the player's head in front of the name, as in the current game (clients with this add-on).")
            .define("native_profile_head", true);
        NATIVE_DEBUG_SCREEN = b.comment("The F3 debug screen shows the current game's entries and layout.")
            .define("native_debug_screen", true);
        NATIVE_SCREENS = b.comment("Container screens (layouts, labels, widgets) match the current game.")
            .define("native_screens", true);
        NATIVE_ITEM_TOOLTIPS = b.comment("Item tooltips as in the current game: every charged crossbow projectile with its details, container contents",
                "and \"???????\" on any item that carries them (not only shulker boxes), no author line on the five Mojang-signed paintings.")
            .define("native_item_tooltips", true);
        NATIVE_ELYTRA_WING_SMOOTHING = b.comment("Elytra wings ease into their pose per game tick for every entity wearing one, as in the current game",
                "(1.21.1: per rendered frame for players, instantly for mobs).")
            .define("native_elytra_wing_smoothing", true);
        NATIVE_SOUND_ENGINE = b.comment("Sound engine and subtitle overlay behave as in the current game.")
            .define("native_sound_engine", true);
        NATIVE_HAND_ANIMATION = b.comment("First-person hand and item animations match the current game.")
            .define("native_hand_animation", true);
        NATIVE_BLOCK_ENTITY_RENDERERS = b.comment("Block-entity renderers (chests, bells, banners, sign text...) match the current game.")
            .define("native_block_entity_renderers", true);
        NATIVE_MENU_DATA = b.comment("Menus use the current game's server data: the smithing table's recipe-error flag, the stonecutter's",
                "recipe list (order and filtering, sent to clients with this add-on) and the mount saddle slot from the",
                "can_equip_saddle entity tag.")
            .define("native_menu_data", true);
        NATIVE_WORLD_OPTIONS = b.comment("The current game's World Options screen (difficulty, in-world game rule editor, game mode, commands,",
                "restrictions); the server answers the game-rule query and set packets of clients with this add-on.")
            .define("native_world_options", true);
        NATIVE_UI_SOUNDS = b.comment("The current game's UI sound category: button clicks, toasts and other interface sounds have their own",
                "volume slider, keep playing while paused, and the sliders play previews on the title screen.")
            .define("native_ui_sounds", true);
        NATIVE_MULTIPLAYER_OPTIONS = b.comment("The pause menu's Open to LAN button opens the current game's LAN options screen: LAN on/off (a published world can be",
                "closed again, other players are disconnected), port change, and game mode / commands for other players applied at once.")
            .define("native_multiplayer_options", true);
        NATIVE_DROPPED_ITEMS = b.comment("Dropped items float and stack by their model's real size, as in the current game: they hover 1/16 block",
                "above their lowest point, and flat items fan out by their own thickness while thicker models scatter.")
            .define("native_dropped_items", true);
        b.pop();
        b.comment("Engine timing, explosion, collision and game-event details of the current game.").push("native_engine");
        NATIVE_CLOCK_BEFORE_LEVELS = b.comment("The overworld day time and the datapack and End clocks advance once per server tick after the tick functions and before any", "dimension ticks, as the current game's clock manager does (1.21.1 advanced the day time in the middle of the overworld tick).", "Sleeping then ends exactly on the wake-up time and sky darkening, daylight detectors and spawn light change on the native tick.", "FARM WARNING: day-time-driven clocks and daylight-detector timers run one tick earlier than in 1.21.1.")
            .define("native_clock_before_levels", true);
        NATIVE_PLAYERS_ALWAYS_TICK = b.comment("Every player is ticked by its dimension, also when its chunk is not entity-ticking (spectators that generate no chunks, the", "tick after a teleport into a chunk that is not ticking yet).")
            .define("native_players_always_tick", true);
        NATIVE_SPAWNING_CHUNKS = b.comment("The spawning-chunk loop of the current game: every chunk within 128 blocks of a player gains inhabited time (regional", "difficulty) even when it is only block-ticking, and the per-tick shuffle only covers those chunks.")
            .define("native_spawning_chunks", true);
        NATIVE_IMPULSE_SYNC = b.comment("An entity pushed in a loaded chunk outside the simulation distance is sent to clients at once, as in the current game.")
            .define("native_impulse_sync", true);
        NATIVE_ITEM_SPAWN_RANDOM = b.comment("A dropped item's initial motion comes from the item's own random source, not the level's (random order only).")
            .define("native_item_spawn_random", true);
        NATIVE_BLOCKLIKE_EXPLOSION_RULES = b.comment("Armor stands, paintings, item frames and leash knots follow the current game's explosion rules: wind charges never move them,", "block-keeping explosions with mobGriefing off and explosions from an entity in water leave hanging entities alone, and with", "mobGriefing off no damage caused by a mob breaks them.", "FARM WARNING: item-frame and armor-stand displays survive creepers on servers with mobGriefing off.")
            .define("native_blocklike_explosion_rules", true);
        NATIVE_EXPLOSION_PUSH = b.comment("Explosion knockback goes through each entity's push (wind charges are not moved, arrows stuck in a block stay put, hanging", "entities break, fixed item frames do not) and every pushed entity is synced to clients at once, as in the current game.")
            .define("native_explosion_push", true);
        NATIVE_EXPLOSION_REDIRECTS_PROJECTILES = b.comment("An explosion that reaches a fireball or a wind charge makes the explosion's cause its owner (none for an unowned blast).")
            .define("native_explosion_redirects_projectiles", true);
        NATIVE_EXPLOSION_CENTRE_ENTITY = b.comment("An entity exactly at an explosion's centre is still damaged (with no knockback), as in the current game.")
            .define("native_explosion_centre_entity", true);
        NATIVE_EXPLOSION_EXPOSURE_ONCE = b.comment("Explosion knockback uses the exposure measured before the damage (a mob that teleports when hurt keeps it).")
            .define("native_explosion_exposure_once", true);
        NATIVE_EXPLOSION_FIRE_RANDOM = b.comment("Fire placed by explosions draws from the level's random source (random order only).")
            .define("native_explosion_fire_random", true);
        NATIVE_PROJECTILE_BORDER_HIT = b.comment("Thrown items, fireballs, shulker bullets, llama spit, firework rockets and fishing hooks hit the world border instead of", "flying through it; a fishing hook bounces back. Ender pearls thrown at the border land inside it.")
            .define("native_projectile_border_hit", true);
        NATIVE_PORTAL_FALL_RESET = b.comment("A player falling through an end portal or end gateway (or a nether portal while players_nether_portal_default_delay is 0)", "has its fall distance reset, as in the current game.")
            .define("native_portal_fall_reset", true);
        NATIVE_NO_PHYSICS_COLLISION_RESET = b.comment("A no-physics move (spectators, returning tridents) clears the collision flags.")
            .define("native_no_physics_collision_reset", true);
        NATIVE_BORDER_CLAMP = b.comment("Positions clamped to the world border (nether portal exits) use the current game's 0.00001-block margin instead of one block.")
            .define("native_border_clamp", true);
        NATIVE_BORDER_PREVIOUS_TICK_BOUNDS = b.comment("A world border moving in ticks reports last tick's bounds (collision, damage, warnings), one tick behind its size, as natively.")
            .define("native_border_previous_tick_bounds", true);
        NATIVE_DRAGON_PART_LOOKUPS = b.comment("Entity searches list an ender dragon's parts right after the dragon (only when the dragon itself matches) and never return", "the parts of the excluded dragon, as in the current game (selectors with limit= and type=).")
            .define("native_dragon_part_lookups", true);
        NATIVE_PARTICLE_POSITION_CONTEXT = b.comment("Particles collide with blocks as seen from their own height (they pass under scaffolding tops), as in the current game.")
            .define("native_particle_position_context", true);
        NATIVE_EQUIP_EVENTS = b.comment("Saddles and harnesses give the equip vibration (not unequip), and saddling or unsaddling a mount through its inventory or a", "dispenser vibrates, as in the current game.")
            .define("native_equip_events", true);
        NATIVE_JUKEBOX_REMOVAL_STOP = b.comment("A jukebox that is removed or unloaded stops its song and tells allays it stopped, as in the current game.")
            .define("native_jukebox_removal_stop", true);
        NATIVE_CLIENT_MOVE_AUTHORITY = b.comment("Client side only: entities the client does not control (items, orbs, falling blocks) keep their velocity on collisions,", "skip fall checks and keep their on-ground state on purely sideways moves between server updates, as in the current game.")
            .define("native_client_move_authority", true);
        b.pop();
        b.comment("Native advancement, loot function and recipe code of the current game. On = exactly like the current game; off = 1.21.1 behaviour.")
            .push("native_data_code");
        NATIVE_STEPPING_ON_GROUND = b.comment("stepping_on predicates only match an entity that is on the ground (Light as a Rabbit while sinking in powder snow does not count).")
            .define("native_stepping_on_ground", true);
        NATIVE_GRANT_EVERYTHING_QUIET = b.comment("/advancement grant <targets> everything shows no toasts.")
            .define("native_grant_everything_quiet", true);
        NATIVE_AWARD_ORDER = b.comment("Advancements completed by the same event are awarded in the current game's fixed order (by advancement and criterion).")
            .define("native_award_order", true);
        NATIVE_INVENTORY_SLOT_COUNT = b.comment("inventory_changed counts the player's body and saddle slots as empty slots (43 slots).")
            .define("native_inventory_slot_count", true);
        NATIVE_EXPLOSION_FALL_TRIGGER = b.comment("fall_after_explosion uses the last explosion's own impact point and cause, consumed by the next fall.")
            .define("native_explosion_fall_trigger", true);
        NATIVE_REWARD_LUCK = b.comment("Advancement reward loot is rolled without the player's luck.")
            .define("native_reward_luck", true);
        NATIVE_EFFECTS_CHANGED_BATCH = b.comment("Removing several effects at once (milk, totems, death) fires effects_changed once, after all are removed.")
            .define("native_effects_changed_batch", true);
        NATIVE_CUBE_MOB_PREDICATE = b.comment("The native cube_mob entity predicate also matches sulfur cubes.")
            .define("native_cube_mob_predicate", true);
        NATIVE_SMELT_STACK_CAP = b.comment("The furnace_smelt loot function caps its result at the item's max stack size.")
            .define("native_smelt_stack_cap", true);
        NATIVE_ENCHANT_RANDOMLY_COMPAT = b.comment("enchant_randomly with only_compatible finds no enchantment for an enchanted book.")
            .define("native_enchant_randomly_compat", true);
        NATIVE_RECIPE_FORMAT = b.comment("Recipes in the current game's JSON format load (string ingredients, optional smithing slots, files starting with _, data-driven special recipes).")
            .define("native_recipe_format", true);
        NATIVE_RECIPE_ORDER = b.comment("When several recipes match, the one with the smallest id wins, as in the current game.")
            .define("native_recipe_order", true);
        NATIVE_EMPTY_TAG_INGREDIENTS = b.comment("A recipe ingredient whose tag is empty matches nothing (not a barrier).")
            .define("native_empty_tag_ingredients", true);
        NATIVE_RECIPE_COMMAND_COUNT = b.comment("/recipe give and take report the number of recipe book entries, as in the current game.")
            .define("native_recipe_command_count", true);
        NATIVE_SPECIAL_RECIPE_FIELDS = b.comment("Special recipes in the current game's format (fireworks, book cloning, map extending, banner duplicate, shield decoration,", "decorated pot) use their data-driven fields, as in the current game.")
            .define("native_special_recipe_fields", true);
        NATIVE_RECIPE_NOTIFICATIONS = b.comment("show_notification: false hides the unlock toast for every recipe type (clients with this mod), as in the current game.")
            .define("native_recipe_notifications", true);
        NATIVE_INPUT_PREDICATE = b.comment("The player input predicate tests the keys the client reports (clients with this mod), as in the current game.")
            .define("native_input_predicate", true);
        NATIVE_WORLDGEN_CONFIG_FIELDS = b.comment("Worldgen feature fields of the current game are honoured: huge mushroom can_place_on, lake predicates, large dripstone", "replaceable_blocks, root system level test, block lists written inline, geode invalid_blocks.")
            .define("native_worldgen_config_fields", true);
        NATIVE_CHUNK_TRACKING_SHAPE = b.comment("Players are sent the chunks of the current game's view circle (one more ring on the diagonals).")
            .define("native_chunk_tracking_shape", true);
        NATIVE_CODE_OF_CONDUCT = b.comment("Dedicated servers read enable-code-of-conduct and the codeofconduct folder; players with this mod must acknowledge the text, as in the current game.")
            .define("native_code_of_conduct", true);
        NATIVE_CHUNK_BATCH_CLAMP = b.comment("Extra chunk batch acknowledgements cannot drive the unacknowledged batch count below zero.")
            .define("native_chunk_batch_clamp", true);
        NATIVE_RCON_OUTPUT = b.comment("RCON replies join messages without a newline, as in the current game. Off by default: NeoForge's newline fixes multi-line replies.")
            .define("native_rcon_output", false);
        NATIVE_INTERACT_REACH = b.comment("Entity right-clicks are accepted up to the interaction range + 3 blocks, as in the current game.")
            .define("native_interact_reach", true);
        NATIVE_HARDCORE_SPECTATOR_RULE = b.comment("Respawning as a hardcore spectator leaves spectatorsGenerateChunks alone, as in the current game.")
            .define("native_hardcore_spectator_rule", true);
        NATIVE_SPAM_THROTTLE = b.comment("Chat and command spam are counted separately, kick at the threshold, never on singleplayer/LAN, and dedicated servers read",
                "chat-spam-threshold-seconds and command-spam-threshold-seconds, as in the current game.")
            .define("native_spam_throttle", true);
        NATIVE_IDLE_ACTIVITY = b.comment("player-idle-timeout counts movement and key input as activity and never kicks a player watching the end credits.")
            .define("native_idle_activity", true);
        NATIVE_BUILD_MESSAGES = b.comment("Action-bar messages for spawn protection and the minimum build height, as in the current game.")
            .define("native_build_messages", true);
        NATIVE_MOVE_CHECKS = b.comment("Player and vehicle move checks as in the current game: block shapes tested at the old height, the vehicle rejection rule,",
                "and the head turn applied while a teleport is pending.")
            .define("native_move_checks", true);
        NATIVE_TAB_LIST = b.comment("Tab list: players without a score show no score, as in the current game.")
            .define("native_tab_list", true);
        NATIVE_TAB_HAT = b.comment("Tab list faces show the hat layer of players that are not loaded nearby (both sides with this mod).")
            .define("native_tab_hat", true);
        NATIVE_FULL_VELOCITY_SYNC = b.comment("Entity speeds above 3.9 blocks per tick reach clients with this mod in full, as in the current game.")
            .define("native_full_velocity_sync", true);
        NATIVE_COMMANDS_WITH_HIDDEN_CHAT = b.comment("Commands run while the player's chat is set to Hidden; only chat messages are refused, as in the current game.")
            .define("native_commands_with_hidden_chat", true);
        NATIVE_BOOK_PACKET_LIMITS = b.comment("Book edit packets with pages over 1024 characters, more than 100 pages or titles over 32 characters disconnect the sender.")
            .define("native_book_packet_limits", true);
        NATIVE_BLOCK_PREDICTION_TELEPORT = b.comment("A refused block break or placement made before a teleport does not move the player back (client).")
            .define("native_block_prediction_teleport", true);
        NATIVE_CHAT_RESTRICTIONS = b.comment("Chat restrictions as in the current game (client): the chat opens while hidden, client messages stay visible,",
                "red hints under the input, a restriction prompt, and the chat delay pauses with the game.")
            .define("native_chat_restrictions", true);
        b.pop();
        b.comment("Rendering details of the current game (client side; the mipmap and atlas switches apply on the next resource reload).")
            .push("native_render");
        NATIVE_PARTICLE_CAP = b.comment("Near the 16384-particle cap new particles are thinned out and the old ones stay (1.21.1 drops the oldest instead).")
            .define("native_particle_cap", true);
        NATIVE_BLOCK_VARIANT_PICK = b.comment("Random block-model variants (grass, stone, sand rotations...) are picked like the current game, so each position shows",
                "the same variant as there.")
            .define("native_block_variant_pick", true);
        NATIVE_SMOOTH_LIGHTING = b.comment("Smooth lighting samples and blends the neighbouring light like the current game (NeoForge's MC-43968 sampling replaced,",
                "no dark seams next to unlit neighbours).")
            .define("native_smooth_lighting", true);
        NATIVE_ATLAS_MIPMAPS = b.comment("Only block textures are mipmapped, as in the current game: chests, beds, signs, banners, shields, shulker boxes,",
                "decorated pots, armour trims and item textures stay sharp at a distance.")
            .define("native_atlas_mipmaps", true);
        NATIVE_MIPMAPS = b.comment("Mipmaps are made with the current game's per-texture strategies (dense distant leaves, flowers, grass and glass,",
                "dark leaf holes, linear colour averaging) and its texture metadata (built-in resource pack).")
            .define("native_mipmaps", true);
        NATIVE_GLINT_SCALE = b.comment("Enchanted shields and tridents (held and thrown) shimmer with the current game's glint size and texture.")
            .define("native_glint_scale", true);
        NATIVE_ENTITY_SHADOWS = b.comment("Entity shadows reach as far down as in the current game (one block less of fade below the entity).")
            .define("native_entity_shadows", true);
        NATIVE_FIRE_OVERLAY_LIGHT = b.comment("The flames on a burning entity keep the sky light at its position, as in the current game.")
            .define("native_fire_overlay_light", true);
        NATIVE_TNT_RENDER = b.comment("Primed TNT and TNT minecarts flash on the current game's smooth fuse, and a swelling TNT minecart block stays centred.")
            .define("native_tnt_render", true);
        NATIVE_CROSSED_ARMS_ITEM = b.comment("The item held in crossed arms (villagers, wandering traders, witches) sits where the current game draws it.")
            .define("native_crossed_arms_item", true);
        NATIVE_STUCK_ITEMS = b.comment("Arrows and bee stingers stuck in players are placed like the current game (body parts only, stingers on the skin)",
                "and stingers use the current game's model.")
            .define("native_stuck_items", true);
        NATIVE_PARTICLE_COLOURS = b.comment("Glow squid ink and panda sneeze particles have the current game's colours.")
            .define("native_particle_colours", true);
        NATIVE_ENTITY_CULLING = b.comment("Entities are culled like the current game: leashed mobs stay drawn while their holder is in view, thrown tridents and",
                "minecarts use the current game's culling boxes, and new thrown items, eyes of ender and wind charges are hidden by their",
                "distance to the camera, not to the player.")
            .define("native_entity_culling", true);
        NATIVE_CLOCK_DIMENSION = b.comment("A clock shows the time only in the overworld; in other dimensions it spins, as in the current game.")
            .define("native_clock_dimension", true);
        NATIVE_DRAGON_DEATH = b.comment("The dying ender dragon dissolves smoothly in the current game's pixel order, without the red hurt flash.")
            .define("native_dragon_death", true);
        b.pop();
        b.comment("Data formats and small behaviours of the current game (cauldrons, dispensers, text components, packs, worldgen).")
            .push("native_data_formats");
        NATIVE_CAULDRON_INTERACTIONS = b.comment("A lava or powder snow bucket does nothing on a cauldron with water above it, and dye washing in a water cauldron", "follows the #cauldron_can_remove_dye item tag, as in the current game.")
            .define("native_cauldron_interactions", true);
        NATIVE_FLINT_DISPENSE = b.comment("A dispensed flint and steel that has nothing to light still counts as used: it loses durability and the dispenser clicks", "as on success, as in the current game.")
            .define("native_flint_dispense", true);
        NATIVE_SPAWN_EGG_DISPENSE = b.comment("A dispensed spawn egg that spawns nothing (monsters on Peaceful) is kept, with no entity-place vibration; eggs of mod", "mobs dispense like vanilla eggs (click and smoke), as in the current game.")
            .define("native_spawn_egg_dispense", true);
        NATIVE_NBT_TEXT = b.comment("nbt text components show highlighted SNBT (plain: true for unstyled SNBT) and interpret: true decodes the NBT value", "itself, as in the current game.")
            .define("native_nbt_text", true);
        NATIVE_TEXT_COMPONENT_VALIDATION = b.comment("Text components with an invalid selector, NBT path or block position fail to load (a command error) instead of", "showing nothing, as in the current game.")
            .define("native_text_component_validation", true);
        NATIVE_STAT_TIME_SUFFIX = b.comment("Time statistics between 30 seconds and 30 minutes read \"min\", not \"m\", as in the current game.")
            .define("native_stat_time_suffix", true);
        NATIVE_PACK_METADATA = b.comment("Data and resource packs written for the current game load: pack.mcmeta min_format/max_format, a description-only", "pack section, and overlays with min_format/max_format.")
            .define("native_pack_metadata", true);
        NATIVE_FIXED_BIOME_LOCATE_Y = b.comment("/locate biome in a single-biome world clamps the reported height to the build range, as in the current game.")
            .define("native_fixed_biome_locate_y", true);
        NATIVE_CHARGED_PROJECTILE_CONTENTS = b.comment("Loot functions that set a crossbow's charged projectiles drop empty stacks (at most 1024 kept), as in the current game.")
            .define("native_charged_projectile_contents", true);
        NATIVE_FLAT_LAYER_BLOCK = b.comment("A superflat layer must name an existing block, as in the current game (1.21.1 turned a missing or unknown block into air).")
            .define("native_flat_layer_block", true);
        NATIVE_OBJECT_TEXT_RENDER = b.comment("Object text components draw inline like the current game: an atlas sprite or a player head (with its hat layer) at",
                "glyph size, in place of their fallback text (client).")
            .define("native_object_text_render", true);
        NATIVE_RESOURCE_OR_ID_ARGUMENTS = b.comment("Loot table, item modifier, predicate and dialog arguments read an id before inline data, and an unknown id fails while",
                "the command is parsed with \"Can't find element\", as in the current game.")
            .define("native_resource_or_id_arguments", true);
        NATIVE_SUGGESTION_MATCHING = b.comment("Command suggestions also match after each '/' of an id (\"mine\" finds story/mine_stone), as in the current game.")
            .define("native_suggestion_matching", true);
        NATIVE_DRAGON_BREATH_POWER = b.comment("The dragon_breath particle has the current game's power option (dragon_breath{power:2}): it is kept in commands and",
                "area effect clouds and scales the particle's speed on clients with this add-on.")
            .define("native_dragon_breath_power", true);
        NATIVE_DENSITY_FUNCTION_TYPES = b.comment("A density function of the removed weird_scaled_sampler type fails to load from a world or server datapack, as in the",
                "current game. The game's own worldgen data and mods keep using it.")
            .define("native_density_function_types", true);
        b.pop();
        SPEC = b.build();
    }

    /** A switch's value, or its default while the config file is not loaded yet (early resource loading). */
    public static boolean on(ModConfigSpec.BooleanValue value) {
        return SPEC.isLoaded() ? value.get() : value.getDefault();
    }

    // Switches that two branches defined for the same native behaviour. Each behaviour has one implementation, gated by
    // the primary switch ANDed with its alias, so a pack that turned either key off keeps getting 1.21.1.

    /** The native ominous banner (name, rarity, data fix, advancements): native_ominous_items AND native_ominous_banner. */
    public static boolean nativeOminousBanner() {
        return on(NATIVE_OMINOUS_ITEMS) && on(NATIVE_OMINOUS_BANNER);
    }

    /** The native ObtainRaidLeaderBannerGoal: native_raid_banner_pickup AND native_raider_banner_goal. */
    public static boolean nativeRaidBannerGoal() {
        return on(NATIVE_RAID_BANNER_PICKUP) && on(NATIVE_RAIDER_BANNER_GOAL);
    }

    /** Mace smashes deal mace_smash damage: native_damage_types AND native_mace_smash_damage_type. */
    public static boolean nativeMaceSmashDamage() {
        return on(NATIVE_DAMAGE_TYPES) && on(NATIVE_MACE_SMASH_DAMAGE_TYPE);
    }

    /** Hive honeycomb from harvest/beehive: native_block_interact_loot AND native_shearing_loot AND native_player_data (both also covered it). */
    public static boolean nativeHoneycombLoot() {
        return on(NATIVE_BLOCK_INTERACT_LOOT) && on(NATIVE_SHEARING_LOOT) && on(NATIVE_PLAYER_DATA);
    }

    /** Pumpkin carving drops carve/pumpkin: native_block_interact_loot AND native_player_data (which also covered it). */
    public static boolean nativeCarveLoot() {
        return on(NATIVE_BLOCK_INTERACT_LOOT) && on(NATIVE_PLAYER_DATA);
    }

    /** Villager follow range 16 and required path 48: native_follow_ranges AND native_villager_follow_range. */
    public static boolean nativeVillagerFollowRange() {
        return on(NATIVE_FOLLOW_RANGES) && on(NATIVE_VILLAGER_FOLLOW_RANGE);
    }

    /** The native baby villager box: native_baby_dimensions AND native_villager_baby_dimensions. */
    public static boolean nativeVillagerBabyDimensions() {
        return on(NATIVE_BABY_DIMENSIONS) && on(NATIVE_VILLAGER_BABY_DIMENSIONS);
    }

    /** Iron golem village strolls draw in native order: native_mob_rng_sources AND native_golem_stroll_rng. */
    public static boolean nativeGolemStrollRng() {
        return on(NATIVE_MOB_RNG_SOURCES) && on(NATIVE_GOLEM_STROLL_RNG);
    }

    /** Sneaking onto slime takes no fall damage: native_slime_sneak AND native_slime_sneak_landing. */
    public static boolean nativeSlimeSneak() {
        return on(NATIVE_SLIME_SNEAK) && on(NATIVE_SLIME_SNEAK_LANDING);
    }

    /** A bucket mob loads its data, then plays its one ambient sound: native_bucket_release_order AND native_mob_bucket_sound. */
    public static boolean nativeBucketRelease() {
        return on(NATIVE_BUCKET_RELEASE_ORDER) && on(NATIVE_MOB_BUCKET_SOUND);
    }

    /** Native breeze, zoglin and warden spawn placements: native_hostile_spawn_placements AND native_undead_spawn_placements. */
    public static boolean nativeSpawnPlacements() {
        return on(NATIVE_HOSTILE_SPAWN_PLACEMENTS) && on(NATIVE_UNDEAD_SPAWN_PLACEMENTS);
    }

    /** Dropped item spread from its own random: native_rng_order AND native_item_spawn_random. */
    public static boolean nativeItemSpawnRandom() {
        return on(NATIVE_RNG_ORDER) && on(NATIVE_ITEM_SPAWN_RANDOM);
    }

    /** No-physics move clears collision flags: native_move_details AND native_no_physics_collision_reset. */
    public static boolean nativeNoPhysicsCollisionReset() {
        return on(NATIVE_MOVE_DETAILS) && on(NATIVE_NO_PHYSICS_COLLISION_RESET);
    }

    private ParityConfig() {
    }
}
