# Config: `vbparity-common.toml`

Every switch, generated from the code (320 switches). Unless the table says otherwise, a switch defaults to
`true`: exactly like the current game. Set one to `false` to keep 1.21.1 behaviour for that part.
Sections are the TOML tables.


## `[native_vanilla_changes]`

| Switch | Default | What it does |
|---|---|---|
| `native_wandering_trader` | `true` | Wandering trader offers: 2 buying + 2 uncommon + 5 common, from per-world random sequences. |
| `native_wolf_food` | `true` | Wolves also eat fish and rabbit stew, as in the current game. |
| `golden_dandelion` | `true` | The golden dandelion and its baby age lock. |
| `native_composter_roll` | `true` | Composter chance rolled as an integer out of 100, as in the current game. |
| `native_mob_cap` | `true` | Natural spawning checks the global mob cap once per tick, as in the current game. |
| `native_chunk_generation_spawns` | `true` | No animals spawn with new chunks while doMobSpawning is off. |
| `native_zombie_villager_conversion` | `true` | Villagers turned into zombie villagers get no new equipment roll. |
| `native_gamerules` | `true` | Registers the current game's tntExplodes and spawnMonsters gamerules. |
| `native_witch_hut_cats` | `true` | Witch hut cats behave as in the current game (random colour; vanilla bug MC-147659 that NeoForge fixes). |
| `native_huge_mushrooms` | `true` | Huge mushrooms only replace what the current game lets them replace. |
| `native_lunge_grace` | `true` | The lunge dash's fall-damage grace applies to every mob, not only players. |
| `native_frog_sensor_delay` | `true` | Frog and tadpole brain sensors draw their start delay from the mob's own random, as in the current game. |
| `native_wolf_armor_shearing` | `true` | Shearing wolf armor works like all equipment shearing in the current game (drop point, shear game event, player_sheared_equipment and its Shear Brilliance advancement trigger). |
| `native_vanilla_tags` | `true` | Vanilla block tags get the current game's members (small flowers replaceable by trees, saplings and flowers mineable with an axe, and so on). Applied when a world loads. |
| `native_fall_subtitles` | `true` | Every block fall sound gets the current game's fall subtitle. Applied when resources load. |
| `native_baby_zombie_arms` | `true` | Baby zombies holding an item keep their arms down, as in the current game. |
| `native_item_components` | `true` | Swords get the current game's tool rules and animal armour has no enchantability, as in the current game. Applied at startup. |
| `native_gamerule_ids` | `true` | Gamerules also answer to the current game's snake_case ids in commands (locator_bar, keep_inventory, ...). |
| `native_hopper_defaults` | `true` | A hopper saved without a transfer cooldown loads with the current game's 'no cooldown' value (-1). |
| `native_trees_replace_flowers` | `true` | Growing trees replace small flowers in their way, as in the current game. |
| `native_sapling_bonemeal` | `true` | Bone meal is refused on a sapling whose tree would start above the build limit, as in the current game. |
| `native_block_bounce` | `true` | Slime blocks and beds bounce every entity with the current game's formula (bed 0.75, gravity and drag compensation). |
| `native_dispenser_leash_shears` | `true` | A shears dispenser cuts a mob's leashes before shearing it, as in the current game (always on for sulfur cubes). |
| `native_spawn_details` | `true` | Spawn details as in the current game: zombie reinforcements are the caller's own kind, leader zombies spawn at full health, trial spawners skip the block-below check, and mobs keep away from the world spawn only in its dimension. |
| `native_mob_conversions` | `true` | Mob conversions (zombie to drowned, villager to witch, slime splits and the rest) carry over what the current game carries over: effects, absorption, leash, passengers, tags, team, name, persistence and equipment as the current game decides. |
| `native_infestation_spawner_rule` | `true` | Silverfish and endermite spawners ignore the 5-block 'player too close' check, as in the current game. |
| `native_ghast_movement` | `true` | Ghasts have the flying_speed attribute and test their path with the current game's swept block check. |
| `native_flying_travel` | `true` | Ghasts and phantoms on the ground keep air drag (0.91) instead of block friction, as in the current game. |
| `native_witch_throw` | `true` | Witches throw potions at 0.45 speed at 2 blocks or less, as in the current game. |
| `native_climber_arrival` | `true` | Climbing mobs reach a climb target within their own width (NeoForge's MC-94054 1-block minimum off), as in the current game. |
| `native_slime_squish` | `true` | Slime and magma cube squish is interpolated between ticks, as in the current game. |
| `native_swell_goal` | `true` | Creepers stop swelling at a dying target, as in the current game. |
| `native_vex_owner` | `true` | Vexes save their owner, so they keep it after a reload, as in the current game. |
| `native_charged_creeper_loot` | `true` | Charged-creeper heads come from the minecraft:charged_creeper loot tables, as in the current game. |
| `native_datapack_tags` | `true` | The enderman stare disguise reads the current game's #gaze_disguise_equipment tag. |
| `native_hurting_projectile_tick` | `true` | Fireballs, wither skulls and dragon fireballs move with the new velocity, to the exact hit point, before they hit, as in the current game. |
| `native_wither_skull_spawn` | `true` | Wither skulls start with their hitbox at the head that shot them, as in the current game. |
| `native_dragon_perch_knockback` | `true` | A perched or hovering ender dragon ignores knockback, as in the current game. |
| `native_dragon_death_parts` | `true` | The ender dragon's part hitboxes rise with it while it dies, as in the current game. |
| `native_dragon_saved_state` | `true` | The ender dragon saves its perch damage counter, and a death timer past 200 still finishes the death. |
| `native_dragon_fight_load_check` | `true` | The dragon fight waits until the arena's entities are loaded, as in the current game. |
| `native_dragon_respawn_persistence` | `true` | A dragon respawn in progress is saved and resumes after a reload; it stops when its crystals are gone. |
| `native_respawn_crystal_radius` | `true` | Respawn crystals are looked for 3 blocks from the exit portal centre, as in the current game. |
| `native_exit_portal_drops` | `true` | Activating the exit portal breaks the blocks in its way with drops, as in the current game. |
| `native_exit_portal_placement` | `true` | A new exit portal stops its bedrock search at y 63 and never goes below the world bottom + 1, as in the current game. |
| `native_gateway_refill` | `true` | The end gateway list refills in the same seeded order once all 20 are used, as in the current game. |
| `native_dragon_fight_dimensions` | `true` | Dimension types can turn the dragon fight on or off with has_ender_dragon_fight, as in the current game. |
| `native_raid_leader_cleanup` | `true` | A raid captain who leaves the raid is no longer its wave's leader, as in the current game. |
| `native_raider_banner_goal` | `true` | Alias of native_villages.native_raid_banner_pickup (one implementation); false here also turns that off. |
| `native_shulker_peek_dimensions` | `true` | A floor shulker's eye height grows while it opens, as in the current game. |
| `native_shulker_scaled_bounds` | `true` | Scaled shulkers test attachment and lid pushes with a centred box, and slide by their scale when teleporting. |
| `native_shulker_bullet_tick` | `true` | Shulker bullets move before they hit and drop a target that is not in their dimension, as in the current game. |
| `native_ravager_roar` | `true` | The ravager roar spares armour stands without mob griefing and pushes players on their own client, as in the current game. |
| `native_patrol_spawner` | `true` | The patrol spawner makes its random draws during the first five days too, as in the current game. |
| `native_phantom_spawner_rng` | `true` | The phantom group size is rolled after the spawn checks, as in the current game (unless a mod sets the count). |
| `native_ominous_banner` | `true` | Alias of native_villages.native_ominous_items for the banner part (one implementation); false here also gives the 1.21.1 banner. |
| `native_breeze_shoot` | `true` | Breezes always fire once charged, also at close range, from the current game's firing height. |
| `native_breeze_target_memory` | `true` | Breezes keep their target for 100 checks after losing sight of it, as in the current game. |
| `native_breeze_long_jump` | `true` | Breeze long jumps use follow range, Jump Boost and the honey-block rule, as in the current game. |
| `native_breeze_animations` | `true` | Breezes play the current game's idle, inhale and jump animations (client). |
| `native_end_ambient_light` | `true` | Brightness checks of mobs in the End use the current game's ambient light 0.25 (server side). |
| `native_hostile_spawn_placements` | `true` | Breezes and zoglins spawn on the ground and natural wardens need darkness when a datapack spawns them naturally, as in the current game. One switch with native_undead.native_undead_spawn_placements: either one false gives 1.21.1 for all three (placement types read at startup). |
| `native_fireball_render` | `true` | Fireballs are hidden for their first 2 ticks within 3.5 blocks of the camera (client). |

## `[native_world]`

| Switch | Default | What it does |
|---|---|---|
| `native_trial_chambers` | `true` | New trial chambers use the current game's rooms and pools (encounter hallways, beds, disposal chutes, waxed copper). |
| `native_chest_loot` | `true` | Structure chests hold leather where saddles were (while saddles are craftable) and no name tags, as in the current game. |
| `native_name_tag_recipe` | `true` | The name tag crafting recipe (paper and a metal nugget). |
| `native_horse_carrots` | `true` | Horses, donkeys and mules eat carrots (heal 3, foal growth 60 ticks, temper 3). |
| `native_end_weather` | `true` | The End has no weather, also with VanillaBackport's End skylight. |
| `native_large_dripstone` | `true` | Large dripstone columns: radius at most 16 and the wind lean clamped to 16 minus the radius. |
| `native_spawn_search` | `true` | New worlds score world spawn candidates as the current game does (climate fitness first, then distance). |
| `native_vegetation_lists` | `true` | Biome vegetation lists of the current game: no sugar cane in deep dark, dripstone caves, grove and snowy slopes, no pumpkins in mushroom fields, meadow grass. |
| `native_stronghold_bias` | `true` | Strongholds can be placed in cherry groves. |
| `native_power_frost_walker` | `true` | Power adds 1.0 damage at level I (+0.5 per level), and Frost Walker does nothing while riding. |
| `native_damage_types` | `true` | Mace smash attacks and ender pearl landings use the mace_smash and ender_pearl damage types. |
| `native_skull_names` | `true` | Renamed mob heads keep their name when broken. |
| `native_stonecutting` | `true` | The current game's stonecutter recipes from stone and deepslate, and its stonecutter recipe ids. |
| `native_recipe_book` | `true` | Recipe book categories and groups of the current game for vanilla recipes. |
| `native_lodestone_advancement` | `true` | Country Lode, Take Me Home is an Adventure advancement (while the native lodestone recipe is on). |
| `native_sky_darken` | `true` | Sky light at dusk and dawn follows the current game's day timeline. |
| `native_per_dimension_border` | `true` | Each dimension has its own world border; the shared border is copied into each dimension the first time a world loads. |
| `native_structure_templates` | `true` | Structure template fixes of the current game (woodland mansion leaves). |
| `native_air_predicates` | `true` | Worldgen checks for air also accept cave air and void air, as the current game's #air checks do. |

## `[native_undead]`

| Switch | Default | What it does |
|---|---|---|
| `native_anger_kill_credit` | `true` | Only real player (or tame wolf) damage gives a player-kill: angry zombified piglins and reloaded neutral mobs no longer count as killed by a player whatever kills them. |
| `native_sun_burn` | `true` | Daylight burning as in the current game: the day is the clock (rain and thunder no longer stop it), only #burn_in_daylight mobs burn, after their movement, dying mobs don't, phantoms wear a head item instead of burning, zombified piglins are not sun-sensitive. |
| `native_mob_item_pickup` | `true` | Mobs pick up weapons by preferred-weapon tags and attack damage, armour by armor and toughness, wither skeletons refuse bows and crossbows, baby piglins don't want crossbows, and piglins stay neutral by #piglin_safe_armor. |
| `native_drowned_navigation` | `true` | Drowned use amphibious navigation, swim only underwater and can break doors, as in the current game. |
| `native_drowned_trident` | `true` | Drowned throw the trident they hold (enchantments apply) and loyalty tridents return to them. |
| `native_drowned_riding` | `true` | Riding drowned don't show the swim pose and turn with any mob they ride. |
| `native_baby_dimensions` | `true` | Baby zombies, husks, drowned, zombie villagers, zombified piglins, piglins, hoglins and zoglins have the current game's hitbox, eye height and seat. |
| `native_villager_type_finalize` | `true` | Zombie villagers that already have villager data (structures, commands, saves) keep their type instead of taking the biome's. |
| `native_brain_follow_range` | `true` | Piglin, piglin brute, hoglin, zoglin, warden and breeze sensors use the follow range; brutes have follow range 12 and wardens 24 (applied at startup). |
| `native_piglin_group_hunting` | `true` | Piglins start a hoglin hunt unless a visible piglin hunted recently (1.21.1: only when no other adult piglin is visible). |
| `native_zoglin_babies` | `true` | Zoglins from eggs, commands and spawners are babies 20% of the time. |
| `native_piglin_inventory_slots` | `true` | Commands reach a piglin's 8 inventory slots at 300-307. |
| `native_undead_spawn_placements` | `true` | Alias of native_vanilla_changes.native_hostile_spawn_placements (one implementation); false here also turns that off. |
| `native_piglin_arm_pose` | `true` | Piglins raise a loaded crossbow even when calm and lower an empty one. |
| `native_leash_persistence` | `true` | A leashed mob never despawns. |
| `native_mob_mace_smash` | `true` | Mobs falling with a mace get the smash damage bonus and do the smash (speed stop, fall-damage grace, sound, dust, area knockback). |
| `native_mace_smash_damage_type` | `true` | Alias of native_world.native_damage_types for the mace part (one implementation); false here keeps player/mob attack damage for smashes. |
| `native_mace_knockback_predicate` | `true` | The smash knockback also spares pets of the target, allies of the attacker and creative-flying players. |
| `native_item_mob_griefing` | `true` | With mobGriefing off, damage caused by a mob does not destroy dropped items. |

## `[native_villages]`

| Switch | Default | What it does |
|---|---|---|
| `native_villager_trades` | `true` | Villager offers come from the current game's data-driven trade sets (every profession and level), drawn from per-world random sequences: the reworked cartographer, the 3-emerald cake and one random stew, librarian candles, the 12-use weaponsmith sword, native dye mixing, and restocks that skip the world's first day boundary. |
| `native_merchant_range` | `true` | The trading screen closes when the villager or wandering trader dies or is more than 4 blocks beyond reach. |
| `native_villager_wheat_sharing` | `true` | Farmers with more than 32 wheat throw half of it to the villagers they meet (1.21.1: every villager throws to farmers). FARM WARNING: wheat moves to other villagers instead of to farmers, which changes bread and breeding setups. |
| `native_villager_bed_claims` | `true` | Villagers never claim a bed someone sleeps in, and a bed a villager sleeps in keeps its claim. FARM WARNING: breeders count free beds the current game's way. |
| `native_villager_baby_dimensions` | `true` | Baby villagers are 0.49 x 0.98 with eyes at 0.63, as in the current game. FARM WARNING: baby-sorting gaps built for the 0.3-wide 1.21.1 baby may stop letting babies through. Also needs native_undead.native_baby_dimensions (one switch family). |
| `native_villager_follow_range` | `true` | Villagers have the default follow range (16) and a required path length of 48, as in the current game. Also needs animals.native_follow_ranges (one switch family). |
| `native_villager_sneak_trade` | `true` | Sneaking players can trade with villagers. |
| `native_villager_breeding_spawn` | `true` | Bred baby villagers skip the spawn roll (no follow-range bonus, never left-handed), as in the current game. |
| `native_villager_loot_flag` | `true` | Villagers keep their saved CanPickUpLoot flag, and a villager that may not pick up loot does not walk to items. |
| `native_villager_data` | `true` | Villager data hooks of the current game: the villager_picks_up item tag, the baby and unemployed hero gift loot tables, NBT loading that resets missing keys, and the villager/variant spawn egg component. |
| `native_raid_spawn_position` | `true` | Raid waves spawn where the current game spawns them: about 98 blocks away shrinking to 8 as the countdown runs, searched in 8 steps around the village from the raid's own random, and the raid gives up after 6 failed attempts. FARM WARNING: raid farm spawn platforms and the chunks that must be loaded differ from 1.21.1. |
| `native_raid_banner_pickup` | `true` | Raiders look for a dropped ominous banner within their follow range, only walk to one they can reach, and keep going until they pick it up. |
| `native_ominous_items` | `true` | The ominous banner has the plain name and Uncommon rarity, and the ominous bottle is Uncommon, as in the current game. Banners made by 1.21.1 still count everywhere; the bottle's rarity is read at startup. |
| `native_wandering_trader_spawn` | `true` | Wandering traders and their llamas look for spawn spots on the motion-blocking heightmap, and the spawner saves its delay and chance as soon as it changes them. |
| `native_trader_llama_targets` | `true` | Trader llamas spit at zombies (not zombified piglins) and illagers. |
| `native_trader_llama_persistence` | `true` | Bred and name-tagged trader llamas no longer despawn. |
| `native_golem_stroll_rng` | `true` | Iron golem village strolls draw their random numbers in the current game's order. Also needs animals.native_mob_rng_sources (one switch family). |

## `[native_blocks]`

| Switch | Default | What it does |
|---|---|---|
| `native_random_tick_range` | `true` | Random ticks, snow and ice, and cauldron filling run in every entity-ticking chunk (the whole simulation distance, forced chunks, portal and pearl tickets), not only within 128 blocks of a player. Thunder stays near players. Nether portals only spawn zombified piglins near a player, never on Peaceful, and their mounts get a portal cooldown. FARM WARNING: crops, cane, bamboo, kelp, copper and other random-tick farms in forceloaded or far chunks start growing. |
| `native_inside_block_path` | `true` | Entities touch every block they pass through during a move (portals, fire, cobweb, berry bushes, tripwire, powder snow...), including when a piston pushes them, not only the blocks they end up in. FARM WARNING: fast item streams and mob drops now trigger blocks they fly through. |
| `native_tripwire` | `true` | Tripwire counts the entity that crossed it even if it has moved on, and waits one tick after release before it can be pressed again. |
| `native_tripwire_hook` | `true` | A tripwire hook stops updating when its own hook was removed during the update (closes the string and hook duplication), and only re-sets string and hooks along the line. FARM WARNING: tripwire-hook and string duplicators stop working. |
| `native_piston_destroy_order` | `true` | Blocks a piston breaks send their removal updates after the push has moved everything, not before. |
| `native_comparator_update_order` | `true` | A container change updates the comparators next to it in north, east, south, west order, through the normal update queue, and never comparators above or below. |
| `native_block_update_order` | `true` | Native block-update order details: beds send no extra updates when placed, flowing fluids update neighbours before shapes, redstone torches send no removal updates when they toggle, jukeboxes update comparators when a finished disc is ejected, and scheduled ticks keep their order when a chunk is saved and reloaded. |
| `native_place_order` | `true` | A block placed with an item reacts (onPlace and its neighbour updates) during the placement, before the place sound, stats and advancement are handled, as in the current game. Place events still fire. |
| `native_no_tool_blocks` | `true` | Stone, weighted and blackstone pressure plates, iron and copper doors, brewing stand, ender chest, bell and lanterns drop without a pickaxe (and break faster without one). |
| `native_bonemeal_targets` | `true` | Bone meal is refused (and not used up) on plants that cannot grow: grass or fern with no room, sea pickles and seagrass that cannot spread, bamboo, dripleaf, fungus, vines, nylium, rooted dirt, azalea, mushrooms and grass at the build limit. |
| `native_azalea_pathfinding` | `true` | Mobs path around azalea bushes instead of into them. |
| `native_moving_piston_spawn` | `true` | Mobs never spawn on a block that a piston is moving. |
| `native_block_sounds` | `true` | The monster spawner uses its own block.spawner sounds, an arrow hitting amethyst plays only the chime, iron blocks, bars, doors, trapdoors and heavy pressure plates use the iron sound set, and note blocks on copper blocks play trumpets. |
| `native_map_colors` | `true` | Redstone lamps are orange and ripe wheat is yellow on maps. |
| `native_snowy_spread` | `true` | Grass and mycelium spreading under any #snow block (powder snow too) come out snowy. |
| `native_block_interact_loot` | `true` | Sweet berry, glow berry, honeycomb and carved-pumpkin seed drops come from the harvest/ and carve/ loot tables (datapack-editable), as in the current game. |
| `native_rng_order` | `true` | Random calls in the current game's order and from the same sources (berry bush, bamboo, cocoa, furnace XP, hopper container entities, turtle eggs, fire burning TNT), and drop offsets (composter, jukebox) with no random height. |
| `native_bubble_column_postprocess` | `true` | Bubble columns over generated magma blocks and soul sand form when the chunk is generated. |
| `native_bubble_columns` | `true` | Bubble columns as in the current game: the strong push wherever the block above has no collision or fluid, flying players and stuck arrows are not moved, projectiles get the unclamped push, boats splash rarely. |
| `native_fire_contact` | `true` | Fire re-ignites a burning entity for 8 seconds, and players standing in fire build up extra burn time. |
| `native_default_rotation` | `true` | Standing banners and signs and ceiling hanging signs default to rotation 8 (as /setblock places them). |
| `native_container_lock` | `true` | A locked container's sound plays at the container for everyone nearby, and a locked double chest names itself. |
| `native_bookshelf_slots` | `true` | Chiseled bookshelf slots are even thirds of the face. |
| `native_command_block_placement` | `true` | An impulse or repeating command block placed against power runs once. |
| `native_vanilla_quirks` | `true` | Two vanilla bugs that NeoForge fixes and the current game still has: campfire smoke is tested at the hive position (MC-201374), and mirrored structures split double chests (MC-134110). |
| `native_dragon_egg` | `true` | The dragon egg only teleports onto a block, inside the build height. |
| `native_explosion_xp` | `true` | Ores (and redstone ore, sculk) destroyed by an explosion a player caused drop their XP, as in the current game. |
| `native_end_gateway_pearl` | `true` | An ender pearl leaves an end gateway at rest, facing south. |
| `native_frosted_ice_end` | `true` | Frosted ice in the End only melts from block light (VanillaBackport's End sky light made it melt at once). |
| `native_daylight_detector` | `true` | Daylight detectors read the current game's sun-angle curve. |
| `native_portal_exit` | `true` | Entities leaving a nether portal at a right angle keep moving forward, and a portal delay of 0 teleports at once. |
| `native_dripstone_growth` | `true` | Pointed dripstone grows from any source-water block two above it (waterlogged blocks too). |
| `native_rails` | `true` | Powered and activator rails only pass power through powered rails, and detector rails keep their shape when a structure is rotated 180 degrees. |
| `native_slime_sneak` | `true` | Sneaking onto a slime block deals no fall damage. |
| `native_beacon_validation` | `true` | Beacons refuse effect pairs their pyramid does not allow. |
| `native_trial_spawner` | `true` | A spawn egg retypes a trial spawner for good, and turning spawning off keeps its tracked mobs. |
| `native_fluid_sounds` | `true` | Water and lava ambient sounds play on the ambient volume slider (client). |
| `native_block_details` | `true` | Small native block details: vine/kelp heads turn into body on support updates, light blocks always carry their level, vault loot sees the key, sculk sensors ignore frequency-0 events, minecart mounting returns PASS, composter particle box, and block-entity NBT defaults. |
| `native_minecart_rider_push` | `true` | A minecart rider's movement keys push the cart from rest (0.001 per tick), not the rider's own motion. |
| `native_furnace_minecart` | `true` | Furnace minecarts: only refuelling re-aims them, and their push keeps its length and direction along the track. |
| `native_vehicle_explosions` | `true` | With mobGriefing off, mob explosions do not damage minecarts and boats. |
| `native_minecart_physics` | `true` | Minecart physics details: a rider's projectiles get at most 0.4 per axis of the cart's motion, off-rail carts step on blocks twice per tick, and the double-precision speed caps. |
| `native_tnt_minecart` | `true` | TNT minecart explosions are credited to whoever lit them, and non-burning projectiles do not light them. |
| `native_minecart_details` | `true` | Minecarts save FlippedRotation and HasTicked. |

## `[animals]`

| Switch | Default | What it does |
|---|---|---|
| `native_sheep_grazing` | `true` | Sheep try to graze every 500 ticks on average (lambs 25), as in the current game (adjustedTickDelay). |
| `native_bee_foraging` | `true` | Bee foraging and hive travel as in the current game: 600-tick known-flower return, 48-block range, 2400-tick travel limit, reachable-flower search over #bee_attractive, glow berries count toward the crop cap, paths beside fire, any rain sends bees home, leads drop at the hive. |
| `native_bee_flower_effects` | `true` | Feeding a bee a wither rose or an open eyeblossom uses it up and gives Wither or Poison instead of breeding. |
| `native_beehive_explosion_anger` | `true` | Explosions that hit a beehive or bee nest anger the nearby bees. |
| `native_flying_drag` | `true` | Bees and parrots on the ground keep the air drag 0.91 vertically, as in the current game. |
| `native_worldgen_nest_shuffle` | `true` | Natural bee nests pick their side from the world-generation random (seeded). |
| `native_follow_ranges` | `true` | Bee, allay, llama and trader llama follow range 16 with the current game's required path length (48/48/40/40). |
| `native_saddle_drop` | `true` | Saddled pigs and striders drop their saddle only when doMobLoot is on. |
| `native_mooshroom_stew` | `true` | Only adult brown mooshrooms take stew flowers; other flowers fall through to the normal interaction. |
| `native_rabbit_hops` | `true` | Rabbit jumps as in the current game: strolling rabbits hop up blocks, standing jumps have lift, 15-tick jumps. |
| `native_animal_dismount` | `true` | Riders leaving any animal are placed on free floor beside it, as for pigs. |
| `native_gift_loot` | `true` | Turtle scutes and armadillo brushing drop from the gameplay/turtle_grow and brush/armadillo loot tables (turtle scute at Y+0). |
| `native_armadillo_shedding` | `true` | Armadillo shedding follows doMobLoot, counts down for babies too, and drops from gameplay/armadillo_shed. |
| `native_shearing_loot` | `true` | Sheep and mooshroom shearing and beehive honeycomb drop from the current game's shearing/harvest loot tables. |
| `native_sheep_loot` | `true` | Sheep death loot uses the current game's table structure (entities/sheep wraps the colour wool tables). |
| `native_bat_spawning` | `true` | Bats spawn below the world surface on #bats_spawnable_on, with no Halloween bonus. |
| `native_mob_data` | `true` | Mob data hooks of the current game: turtle home fallback, frogspawn and collar-dye/panda-food/allay tags, untaming without an owner, ordered-to-sit pets, fox trust reload, anger NBT keys, and the goat-in-any-boat advancement. |
| `native_mob_rng_sources` | `true` | Water-animal XP, axolotl play-dead and squid movement draw from the current game's random sources. |
| `native_water_creature_babies` | `true` | Squid, glow squid and dolphins can be babies (5%/5%/10% of spawn groups), as in the current game. |
| `native_salmon_sizes` | `true` | Salmon come in small, medium and large sizes. |
| `native_dolphin_ai` | `true` | Dolphin AI of the current game: follow moving boats and ridden nautiluses, air search, item-play MOVE flag, boarding cooldown. |
| `native_squid_swim` | `true` | Squid set their swim velocity once per stroke and let it decay, so pushes carry over. |
| `native_bucket_drops_leash` | `true` | Bucketing a leashed mob drops the lead. |
| `native_bucket_release_order` | `true` | A released bucket mob loads its bucket data before it makes its ambient sound. |
| `native_neutral_anger` | `true` | Neutral-mob anger as in the current game: game-time deadline, refreshed while fighting, creative/spectator/peaceful forgiveness. |
| `native_pet_alliance` | `true` | Pets are allies of their owner both ways (sweeps skip them), allays of their liked player, and a pet's own team wins. |
| `native_pet_owner_lookup` | `true` | Pet owners are found in any dimension (death messages), and sitting pets ignore owners in other dimensions. |
| `native_fox_pounce` | `true` | Fox crouch depth 5 before pouncing and the current game's pounce pitch. |
| `native_polar_bear_cubs` | `true` | Polar bear cubs do not hunt foxes. |
| `native_parrot_imitations` | `true` | Parrots imitate the creaking, parched, camel husk, zombie nautilus and zombie horse with their own sounds; happy ghast is silent. |
| `native_mount_fall_damage` | `true` | Riders of horses, camels and llamas take their own fall damage. |
| `native_skeleton_horse` | `true` | Skeleton horses never panic, persistent trap horses stay, and skeleton foals never grow up. |
| `native_goat_ram_griefing` | `true` | Goats ram armour stands only while mobGriefing is on. |
| `native_goat_horns` | `true` | Kid goats keep their horn flags and can't drop horns; every goat uses the normal horn-break sound. |
| `native_strider_warmth` | `true` | A strider riding a warm strider is warm. |
| `native_horse_armor_sound` | `true` | Equipping horse armour plays entity.horse.armor. |

## `[native_player]`

| Switch | Default | What it does |
|---|---|---|
| `native_item_resting_block_effects` | `true` | Item entities resting on the ground apply inside-block effects every tick (cactus and fire destroy them about 4x faster). FARM WARNING: changes farm rates or outputs. |
| `native_item_explosion_rules` | `true` | Wind charges never push items; with mobGriefing off, block-keeping explosions leave items alone. FARM WARNING: changes farm rates or outputs. |
| `native_item_lava_sound` | `true` | Items burning in lava sizzle only every 10th tick or when destroyed; silent entities make no burn sound. |
| `native_pickup_stat` | `true` | The picked_up statistic and the take animation count the whole stack even when only part of it fits (vanilla behaviour NeoForge changed). |
| `native_xp_orb_follow` | `true` | Experience orbs look for the nearest player every tick (1.21.1: every 20 ticks). FARM WARNING: changes farm rates or outputs. |
| `native_xp_orb_physics` | `true` | Experience orb movement, landing bounce, unstuck rule and spawn spread as in the current game (bottle o' enchanting orbs leave the face that was hit). FARM WARNING: changes farm rates or outputs. |
| `native_kill_credit` | `true` | Only tamed wolves give their owner kill credit; the credit (and an offline owner) is kept by UUID and saved with the mob. FARM WARNING: changes farm rates or outputs. |
| `native_spawner_xp` | `true` | A spawner mined with Silk Touch still drops its 15-43 XP (the fix NeoForge applies is undone). |
| `native_fall_damage` | `true` | Fall damage floor(distance + 1e-6 - safe) with the landing tick counted; landing particles and the stalagmite +2.5 as in the current game. FARM WARNING: changes farm rates or outputs. |
| `native_slime_sneak_landing` | `true` | Alias of native_blocks.native_slime_sneak (one implementation); false here also turns that off. |
| `native_jump_velocity` | `true` | A jump keeps a higher upward speed than the jump power (holding jump on slime, rising bouncers). |
| `native_glide_climbable` | `true` | Gliding into ladders or scaffolding stops the glide; vines (#can_glide_through) are not climbable while gliding. |
| `native_sprint_rules` | `true` | Client sprint start and stop rules (mid-air double tap, blindness and hunger stop a sprint, shallow water while flying). |
| `native_player_impulse_context` | `true` | Player wind-charge and mace fall protection: landing above the impact clears it, other explosions keep it, and no 'moved wrongly' check during the grace time. |
| `native_riptide_passenger` | `true` | Riptide does nothing while riding. |
| `native_velocity_cutoff` | `true` | A player's slow horizontal motion is cut by speed (< 0.003), not per axis. |
| `native_move_details` | `true` | Entity movement details: the fall-reset check looks 8 blocks ahead, tiny moves are applied, pistons ignore cobweb slowdown. |
| `native_flight_toggle` | `true` | Creative flight cannot be toggled while riding a vehicle that cannot jump (client). |
| `native_powder_snow_climb` | `true` | Climbing powder snow with leather boots checks 'was in powder snow last tick'. |
| `native_pose_priority` | `true` | Swimming wins over gliding for the player pose; swimming starts only with water in the feet block. |
| `native_sweep_attack` | `true` | Sweep attacks while walking (2.5 x speed gate), hurt-then-push, effects only on a successful hit, fixed 3-block reach. FARM WARNING: changes farm rates or outputs. |
| `native_deflect_cooldown` | `true` | Hitting a projectile back resets the attack cooldown. |
| `native_attack_reach` | `true` | The server accepts melee hits up to range + 3 (1.21.1: < range + 1). |
| `native_hurt_trigger_values` | `true` | entity_hurt_player / player_hurt_entity see the damage after the shield and before armour, as dealt and taken. |
| `native_thorns_sound` | `true` | Thorns plays the hurt sound plus thorns.hit for every entity. |
| `native_shield_break_sound` | `true` | A breaking shield plays only the shield break sound. |
| `native_goat_ram_block` | `true` | A blocked goat ram runs the shield logic a second time, as in the current game. |
| `native_crossbow_loading` | `true` | A crossbow loads the moment the charge is full, without letting go. |
| `native_hoe_face` | `true` | A hoe does not till grass, dirt, coarse dirt or paths from the bottom face. |
| `native_arrow_flight` | `true` | Arrow and trident flight as in the current game: block effects along the path and while stuck, nearest target first, world-border bounce, rest point. |
| `native_trident_return` | `true` | A trident bouncing off an entity is deflected (turned 170-190 degrees) as in the current game. |
| `native_shears_stat` | `true` | Every block broken with shears counts toward 'times used'. |
| `native_spectral_trail` | `true` | Spectral arrows leave the white effect particle (client). |
| `native_throwable_tick` | `true` | Snowballs, eggs, pearls, potions and XP bottles apply gravity and drag before moving and hit at the impact point (pearls land 1-2 blocks shorter). |
| `native_bucket_sneak` | `true` | Sneaking with a filled bucket places the fluid beside the clicked block instead of waterlogging or replacing it. |
| `native_firework_gliding` | `true` | Using a firework on a block while gliding boosts instead of planting it. |
| `native_end_portal_interior` | `true` | Completing an end portal breaks (with drops) what was inside the frame. |
| `native_map_pumpkin` | `true` | Players wearing a carved pumpkin (#map_invisibility_equipment) are hidden from other players' maps. |
| `native_consume_game_events` | `true` | Milk and ominous bottles emit the drink vibration; honey emits drink instead of eat. |
| `native_fishing_hook_targets` | `true` | Bobbers bounce off breezes and let go of dying or spectating entities. |
| `native_seagrass_bonemeal` | `true` | Bone meal is refused on seagrass without water above it. |
| `native_placement_context` | `true` | Scaffolding and powder snow can be placed into a space with mobs or items. |
| `native_named_hanging_entities` | `true` | Renamed item frames and paintings keep the name when placed. |
| `native_mob_bucket_sound` | `true` | Alias of animals.native_bucket_release_order (one implementation: data first, then the one ambient sound); false here also turns that off. |
| `native_firework_dispense` | `true` | Dispensed fireworks start centred on the dispenser face. FARM WARNING: changes farm rates or outputs. |
| `native_map_decorations` | `true` | Nether map markers spin with game time; explorer-map markers off the map are clamped to the edge. |
| `native_vanishing_armor_stand` | `true` | Curse of Vanishing items on a broken armor stand are destroyed. |
| `native_equip_location_effects` | `true` | Location-based enchantment effects run once per equipped item and per slot (Soul Speed, Frost Walker), and stop when the item breaks. |
| `native_ownerless_trident` | `true` | A trident with no owner still runs its attacker-side post-attack enchantments (Channeling). |
| `native_unbreaking_approx` | `true` | Unbreaking uses the current game's normal approximation for very large damage amounts. |
| `native_enchant_screen` | `true` | Enchanting table slots with a cost but no enchantment are drawn enabled with no tooltip (client). |
| `native_stew_durations` | `true` | Suspicious stew durations of allium, azure bluet, tulips, oxeye daisy, cornflower, wither rose and lily of the valley. |
| `native_splash_potions` | `true` | Splash potions measure range box-to-box from the impact point. |
| `native_potion_duration_scale` | `true` | Tipped arrows and lingering clouds scale custom effects too (potion_duration_scale); infinite effects stay infinite; a cloud without Duration lasts forever. |
| `native_effect_expiry` | `true` | When absorption runs out, the other effects still tick that tick. |
| `native_weaving_centre` | `true` | Weaving cobwebs centre on the mob's feet block. |
| `native_food_effect_rolls` | `true` | Foods roll their effects once per food (random-call order). |
| `native_anvil` | `true` | The anvil keeps the second item on a rename-only take and shows no cost when nothing would change. |
| `native_chorus_teleport` | `true` | Chorus fruit picks a continuous height in [-8, +8) and resets the fall context only after a successful teleport. |
| `native_ominous_bottle_food` | `true` | Ominous bottles have no food component (foxes no longer drink them). Applied at startup. FARM WARNING: changes farm rates or outputs. |
| `native_elytra_rng` | `true` | The elytra durability tick draws the native random slot pick. |
| `native_rarity` | `true` | Item rarities (name colours) as in the current game. Applied at startup. |
| `native_recipe_book_specials` | `true` | Shulker box dyeing, armour dyeing, tipped arrows, suspicious stews and map cloning are normal recipe-book recipes. Applied when a world loads. |
| `native_ctrl_q` | `true` | Ctrl+Q on a crafting result keeps crafting and throwing while the grid allows. |
| `native_entity_pick` | `true` | Survival pick-block on an entity (boat, minecart, item frame...) selects the matching item from the inventory (client). |
| `native_creative_drop` | `true` | The server accepts a burst of 74 creative item drops (1.21.1: 10). |
| `native_recipe_book_placement` | `true` | Recipe-book auto-fill also moves stacks with non-default components. |
| `native_stonecutter_order` | `true` | Stonecutter buttons in recipe id order. |
| `native_player_data` | `true` | Native data for player content: Soul Speed's efficiency gate and tag-based tool, dye and book recipes and unlocks. Applied when a world loads. |
| `native_player_fixes` | `true` | Small engine fixes from the current game: XP level saturation, NaN damage, Health 5 for items and orbs loaded without one, item entity names, block-entity data ids, honey and mud stats, brush loot tool, knockback random source. |

## `[native_systems]`

| Switch | Default | What it does |
|---|---|---|
| `native_no_spawn_chunks` | `true` | No spawn chunks: the area around the world spawn unloads like any other chunk once no player, forced chunk or portal ticket holds it, and the spawnChunkRadius rule has no effect. FARM WARNING: iron farms, raid farms, item sorters and redstone clocks that relied on spawn chunks stop when nobody is near. |
| `native_dimension_activity` | `true` | A dimension stays active (entities and block entities tick) while any player, forced-chunk, portal or ender-pearl ticket is in it, and its empty timer only runs while the game runs normally. FARM WARNING: portal-fed and pearl-loaded farms in an otherwise empty dimension keep running (1.21.1 froze them after 15 s). |
| `native_persistent_portal_tickets` | `true` | Portal chunk tickets are saved with the world and resume with their remaining time after a restart; their countdown pauses while the chunk is not loaded. FARM WARNING: portal chunk loaders survive restarts. |
| `native_fire_spread_radius` | `true` | The fire_spread_radius_around_player game rule (default 128, -1 = everywhere, 0 = never; doFireTick false still stops fire): fire only spreads and burns out, lava only ignites and lightning only places fire within that distance of a player. FARM WARNING: fire- and lava-based farms far from every player stop burning. |
| `native_pause_when_empty` | `true` | Dedicated servers read pause-when-empty-seconds from server.properties (default 60; 0 or less = never) and stop ticking every dimension that long after the last player leaves. FARM WARNING: nothing runs on an empty server, not even forced or portal-loaded chunks. Set the property to 0 to keep 1.21.1 behaviour. |
| `native_mob_dimensions` | `true` | Bee (0.55 x 0.5) and rabbit (0.49 x 0.6, baby 0.24 x 0.4) hitboxes of the current game. FARM WARNING: bee and rabbit farms built around the old box sizes may let them through gaps or stop doing so. |
| `native_pvp_gamerule` | `true` | The pvp game rule (also in singleplayer and LAN); the server.properties pvp flag still applies too. |
| `native_nether_portal_gamerule` | `true` | The allow_entering_nether_using_portals game rule. |
| `native_command_blocks_gamerule` | `true` | The command_blocks_work game rule (default true) replaces the server.properties enable-command-block flag, and editing a command block while they are disabled still saves the command. |
| `native_spawner_blocks_gamerule` | `true` | The spawner_blocks_work game rule: mob spawners, trial spawners and spawn-egg retyping. |
| `native_player_movement_gamerule` | `true` | The player_movement_check game rule (the moved-too-quickly check for all movement). |
| `native_portal_creative_delay` | `true` | New worlds default players_nether_portal_creative_delay to 0, as in the current game. |
| `native_spawn_invulnerability` | `true` | Join and respawn protection as in the current game: a player cannot be hurt, and their movement, use and interaction packets are ignored, until their client reports the level loaded (at most 60 ticks; clients without this mod time out), and from death until respawn. Replaces the fixed 60-tick protection and its PvP fall-damage exception. Ender pearl damage applies while changing dimension. |
| `native_respawn_search` | `true` | World-spawn respawn search: spots with liquid are rejected, at most 1024 candidates, in every dimension. |
| `native_server_properties` | `true` | spawn-animals=false and spawn-npcs=false no longer delete loaded animals and villagers (the current game has no such keys). |
| `native_attributes` | `true` | The tempt_range, camera_distance, name_tag_distance and below_name_distance attributes, read where the current game reads them. |
| `native_commands` | `true` | The current game's new commands: rotate, swing, stopwatch (and execute if stopwatch), version, dialog, fetchprofile, attribute ... base reset and datapack create. |
| `native_team_color` | `true` | /team modify <team> color takes only the 16 colours, and color reset clears it as in the current game. |
| `native_spawn_rotation` | `true` | /setworldspawn and /spawnpoint take a rotation (yaw and pitch); the world spawn can be in any dimension. |
| `native_schedule_macro` | `true` | /schedule refuses macro functions, as in the current game. |
| `native_gamemode_default` | `true` | /gamemode on the singleplayer host also changes the world's default game mode. |
| `native_command_messages` | `true` | Command feedback messages and the spectate restriction of the current game. |
| `native_dialogs` | `true` | The data-driven dialog registry and the dialog command. |
| `native_worldborder` | `true` | /worldborder times are game ticks (with s/d/t units) and the border moves on game time, as in the current game. |
| `native_time` | `true` | World clocks, timelines and the current game's /time grammar (of, pause, resume, rate, query time). |
| `native_block_commands` | `true` | /fill, /setblock, /clone and /place: the strict mode and the current game's neighbour updates after placement. |
| `native_text_components` | `true` | Text components read click_event, hover_event and shadow_color, and component arguments are SNBT. |
| `native_snbt` | `true` | The current game's SNBT grammar (mixed lists, hex/binary numbers, bool() and uuid(), escapes). |
| `native_components` | `true` | The current game's item data components (consumable, equippable, tooltip_display, ... and the entity-variant ones). |
| `native_entity_types` | `true` | Per-wood boat and chest boat entity types, splash_potion and lingering_potion, and the mannequin. Old boats and potions in saves are converted on load. |
| `native_nbt_keys` | `true` | Entities and block entities read the current game's NBT keys (equipment, fall_distance, respawn, ...). |

## `[native_client_changes]`

| Switch | Default | What it does |
|---|---|---|
| `native_breath_bar` | `true` | The breath bar shows empty and popping bubbles and plays the bubble-pop warning, as in the current game. |
| `native_sound_data` | `true` | Current-game sound volumes, hearing ranges and subtitles for vanilla sounds (built-in resource pack). |
| `native_music` | `true` | The current game's music: ten newer tracks and the re-weighted menu and biome playlists (built-in resource pack). |
| `native_fog` | `true` | Current-game fog: atmospheric haze, rain fog, linear fog ramps, fixed Nether and boss fog distances. |
| `native_lightmap` | `true` | Current-game lightmap colours (warmer block light, pure white full light, Nether ambient tint). |
| `native_block_models` | `true` | Current-game block and item models (solid torches, redstone torch heads, repeaters, tripwire, honey in hive items...). |
| `native_textures` | `true` | Current-game retextures of vanilla blocks, items, entities and screens (built-in resource pack). |
| `native_baby_models` | `true` | Dedicated baby models, textures and baby horse sounds for the mobs the current game redesigned. |
| `native_mob_models` | `true` | Current-game adult mob models and their textures (rabbit, magma cube, pig saddle and the rest). |
| `native_inactivity_fps` | `true` | Lower the frame rate while minimised or idle, as the current game's default 'AFK' inactivity limit does. |
| `native_cursor_shapes` | `true` | The mouse cursor changes shape over buttons and text fields, as in the current game. |
| `native_borderless_fullscreen` | `true` | Fullscreen is borderless (not exclusive), the current game's default. |
| `native_border_vignette` | `true` | World-border warning vignette blends its colour and uses the current game's moving-border reach. |
| `native_lang` | `true` | Current-game wording for vanilla text (built-in resource pack). |
| `native_baked_beds_signs` | `true` | Beds and signs are drawn as block models with smooth lighting, as in the current game. |
| `native_graphics_options` | `true` | Current-game graphics options (presets, texture filtering and the rest). |
| `native_debug_screen` | `true` | The F3 debug screen shows the current game's entries and layout. |
| `native_screens` | `true` | Container screens (layouts, labels, widgets) match the current game. |
| `native_sound_engine` | `true` | Sound engine and subtitle overlay behave as in the current game. |
| `native_hand_animation` | `true` | First-person hand and item animations match the current game. |
| `native_block_entity_renderers` | `true` | Block-entity renderers (chests, bells, banners, sign text...) match the current game. |
