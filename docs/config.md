# Config: `vbparity-common.toml`

Every switch, generated from the code (484 switches). Unless the table says otherwise, a switch defaults to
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
| `native_mansion_rooms` | `true` | Woodland mansion upper floors pick their 1x1 rooms from all five rooms (the allium greenhouse 1x1_b5 generates). |
| `native_shipwreck_height` | `true` | A shipwreck keeps the height its first chunk gave it in every other chunk it crosses, also after a reload. |
| `native_block_age` | `true` | Ruined portal ageing keeps the slab type (top, double) and the wall and stair properties of the block it moss-covers. |
| `native_keep_persistent_leaves` | `true` | Growing trees leave persistent (player-placed) leaves alone. |
| `native_dungeon_mob_pick` | `true` | Dungeon spawners pick their mob with the current game's draw (one of skeleton, zombie, zombie, spider) while the monster room data map is the default one. |
| `native_underwater_magma` | `true` | Underwater magma only replaces blocks covered on all sides by full faces (not next to lava, plants, slabs...). |
| `native_locate_without_structures` | `true` | /locate structure finds nothing in worlds created with structures off. |
| `native_generated_structure_dir` | `true` | Saved structure templates go to generated/<namespace>/structure (moved from the old structures folder once). |
| `native_jigsaw_padding_check` | `true` | A jigsaw structure whose start piece is inside its dimension padding is not placed, as in the current game (datapacks only). |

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
| `native_villager_type_finalize` | `true` | Villagers and zombie villagers whose type is final (villager data from structures, commands or saves, bred babies, cured or converted villagers) keep it; every other villager takes its biome's type when it spawns, whatever the reason. |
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
| `native_inside_block_path` | `true` | Entities touch every block they pass through during a move (portals, fire, cobweb, berry bushes, tripwire, powder snow...), including when a piston pushes them, not only the blocks they end up in. Honey blocks slow a sliding entity to the native speed for this timing. FARM WARNING: fast item streams and mob drops now trigger blocks they fly through. |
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
| `native_rng_order` | `true` | Random calls in the current game's order and from the same sources (berry bush, bamboo, cocoa, furnace XP, hopper container entities, turtle eggs, fire burning TNT, empty chiseled bookshelf slots), and drop offsets (composter, jukebox) with no random height. |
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
| `native_beacon_shift_click` | `true` | Shift-clicking into a beacon only fills the payment slot with a single payment item; a larger stack moves between inventory and hotbar (NeoForge put one item of any stack into the slot). |
| `native_section_fluid_counts` | `true` | Chunk sections count only random-ticking fluids (lava) as random-ticking fluids: placed water no longer pulls a section into the random-tick pass (which shifted the positions picked in other sections), and fluids are no longer counted twice as blocks when a chunk loads, so a section emptied of water reports empty again. |
| `native_trial_spawner` | `true` | A spawn egg retypes a trial spawner for good, and turning spawning off keeps its tracked mobs. |
| `native_fluid_sounds` | `true` | Water and lava ambient sounds play on the ambient volume slider (client). |
| `native_block_details` | `true` | Small native block details: vine/kelp heads turn into body on support updates, light blocks always carry their level, vault loot sees the key, sculk sensors ignore frequency-0 events, minecart mounting returns PASS, composter particle box, block-entity NBT defaults, pick-block on a decorated pot gives the pot without its contents, sculk charge more than 1024 blocks from its catalyst is dropped, and candle flames sit on exact pixels. |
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
| `native_management_server` | `true` | Dedicated servers read the current game's management-server-* and status-heartbeat-interval properties and, when management-server-enabled=true (default false, as in the current game), run its JSON-RPC management API over a WebSocket (allowlist, bans, operators, players, server state and settings, game rules, push notifications). |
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
| `native_selector_options` | `true` | Entity selectors: team= matches any entity on a team (markers, displays, items...), and team= and type= follow the current game's combination rules (a positive value only first, a tag after a negated type, the same tag only once). |
| `native_item_argument_validation` | `true` | Item arguments check their components when the command runs (arguments.item.malformed), not when it is parsed, so a bad item no longer stops a whole function from loading. |
| `native_item_predicate_argument` | `true` | Item predicate arguments accept any data component after ~ as a presence test, e.g. *[minecraft:food~{}]. |
| `native_resolved_command_text` | `true` | Scoreboard and team names, prefixes, suffixes and fixed number formats resolve selector, score and nbt text when the command runs. |
| `native_playsound_dimension` | `true` | /playsound plays only to targets in the source's dimension and counts and names only the players who heard it. |
| `native_ban_reason` | `true` | A ban without a reason stores no reason and shows the translated default reason (kick screen, /ban, /ban-ip, /banlist). |
| `native_spawn_rotation` | `true` | /setworldspawn and /spawnpoint take a rotation (yaw and pitch); the world spawn can be in any dimension. |
| `native_schedule_macro` | `true` | /schedule refuses macro functions, as in the current game. |
| `native_gamemode_default` | `true` | /gamemode on the singleplayer host also changes the world's default game mode. |
| `native_command_messages` | `true` | Command feedback messages and the spectate restriction of the current game; /op and /deop name each player, the difficulty and enchant errors use the display and custom names, /tick numbers ignore the server locale, and an empty quoted NBT path key is refused. |
| `native_dialogs` | `true` | The data-driven dialog registry and the dialog command. |
| `native_worldborder` | `true` | /worldborder times are game ticks (with s/d/t units) and the border moves on game time, as in the current game. |
| `native_time` | `true` | World clocks, timelines and the current game's /time grammar (of, pause, resume, rate, query time). |
| `native_block_commands` | `true` | /fill, /setblock, /clone and /place: the strict mode and the current game's neighbour updates after placement. |
| `native_text_components` | `true` | Text components read click_event, hover_event and shadow_color, and component arguments are SNBT. |
| `native_snbt` | `true` | The current game's SNBT grammar (mixed lists, hex/binary numbers, bool() and uuid(), escapes). |
| `native_components` | `true` | The current game's item data components (consumable, equippable, tooltip_display, ... and the entity-variant ones). |
| `native_entity_types` | `true` | Per-wood boat and chest boat entity types, splash_potion and lingering_potion, and the mannequin. Old boats and potions in saves are converted on load. |
| `native_nbt_keys` | `true` | Entities and block entities read the current game's NBT keys (equipment, fall_distance, respawn, ...). |
| `native_hurt_by_mob_memory` | `true` | A mob remembers who last hurt it across saves (last_hurt_by_mob), and the memory follows the attacker by UUID while it is unloaded, as in the current game (revenge targets and kill credit survive a reload). |
| `native_conduit_target` | `true` | A conduit keeps its target by UUID (saved even while unresolved) and drops a resolved target that is dead or out of range before attacking, as in the current game. |
| `native_structure_block_strict` | `true` | Structure blocks save the strict flag; a strict structure block places with the current game's strict placement (known shape, no neighbour or shape updates). |
| `native_trial_spawner_configs` | `true` | The minecraft:trial_spawner datapack registry: trial spawner normal_config / ominous_config may name a registry entry, and the generated trial chambers use the registry entries (so datapacks can change them). |
| `native_boat_type_compat` | `true` | Compatibility for the per-wood boat and potion types: EntityType.BOAT / CHEST_BOAT / POTION (and VB's custom boat types) still find the per-wood entities in entity lookups and entity-type predicates. |
| `native_item_spawn_components` | `true` | Entities made from items take the item's custom_data as their data compound; spawn-egg babies take the egg's components before they are added; the spawn egg's entity_place event is at the spawn position. |
| `native_bounce_game_event` | `true` | Bounces on slime blocks, beds and shelf mushrooms emit the current game's minecraft:bounce game event instead of hit_ground (hit_ground is ignored while sneaking; bounce is not). |
| `native_sensor_ranges` | `true` | Every brain mob's sensors use its follow range, and the shared targeting conditions keep the range of the last mob whose sensor ticked, exactly as in the current game. Farm warning: mobs' sight ranges change. |
| `native_float_constants` | `true` | Values the current game uses where this game's code differs: a mob following a path reaches its next node by the block-centre test (node + 0.5, strictly closer than its waypoint distance), also for mobs 1 block wide or more. |
| `native_wall_gate_support` | `true` | Walls and fence gates remain the supporting block for movement queries (getBlockPosBelowThatAffectsMyMovement), matching the current game instead of reading the block beneath them when yOffset > 0.5. |

## `[sweep_env]`

| Switch | Default | What it does |
|---|---|---|
| `native_environment_attributes` | `true` | The current game's environment attributes: dimension types, biomes, timelines and weather drive sky light (and so monster spawning light and day/night checks), beds and respawn anchors, undead burning, bees, cats, creaking hearts, eyeblossoms, firefly bushes, turtle eggs, surface slimes, villager schedules, patrols, raids, piglin zombification, water evaporation, fast lava, fire burnout, snow golems, nether portal piglins, the daylight detector, environment loot conditions, and on the client the sky, sun, moon, stars, sunrise, clouds and fog colours. Datapack timelines, dimension-type and biome "attributes" then change these as in the current game. Farm warning: the day/night sky light follows the native keyframes, so mob farms, daylight detectors and bees run on slightly different times. Off: 1.21.1. |

## `[sweep_mobs]`

| Switch | Default | What it does |
|---|---|---|
| `native_shear_flow` | `true` | Shears and shears dispensers shear sheep, mooshrooms, snow golems and bogged the way the current game does: the mob drops its shearing loot once, with no second pass that re-creates the drops and draws extra random numbers (NeoForge's IShearable path). |
| `native_explosion_block_particles` | `true` | Explosions send the current game's block particles (poof and smoke for ordinary explosions, an enchantment's block_particles list, none for wind charges) to clients that have this mod. |
| `native_collar_dye_component` | `true` | Wolf and cat collars can be dyed with any item in the collar-dye tags that has a dye component, not only dye items. |

## `[residual_entity]`

| Switch | Default | What it does |
|---|---|---|
| `native_portal_cooldowns` | `true` | Boats and minecarts wait 10 ticks, projectiles 2, before they can use a portal again (1.21.1: 300 for both). Farm warning: portal item lines move faster. |
| `native_fire_immune_ticks` | `true` | Entities that are not burning rest at 0 fire ticks (1.21.1: -1), so a lightning strike sets a mob on fire for one tick, not 8 seconds. |
| `native_mount_events` | `true` | Loading, relogging, portal travel, conversions and jockey spawns put riders back on without the entity_mount game event and the started_riding trigger. |
| `native_entity_teleport` | `true` | /tp of non-player entities sets the motion on absolute axes to 0 and takes the riders along across dimensions; spectators follow the entity they spectate through portals; vehicles with a player who has not seen the credits cannot leave the End; nothing can ride an entity that is not saved. |
| `native_boat_passenger_fluids` | `true` | The part of a boat passenger above the boat touches water and lava (waterfalls, boats on lava), as in the current game. |
| `native_fire_sounds` | `true` | The fire extinguish fizz plays for silent entities too, and a water potion hisses when the target is burning now. |
| `native_rotation_clamp` | `true` | Every pitch is wrapped and clamped to -90..90 degrees. |
| `native_vehicle_client_authority` | `true` | A vehicle steered by a player is client-authoritative as in the current game: the server takes on-ground and fall damage from the client's move (clients with this mod send the on-ground flag in a vbparity:vehicle_on_ground payload; vanilla clients keep the 1.21.1 server simulation). |
| `native_breathing` | `true` | Air and drowning as in the current game: no random draws on land or for bubble particles on the server, and Water Breathing, Conduit Power, creative players and lava refill air. While on, NeoForge's LivingBreatheEvent and LivingDrownEvent are not fired. |
| `native_input_order` | `true` | Mobs decay their movement input before their AI runs, so they walk at the current game's speed (2% faster than 1.21.1). Farm warning. |
| `native_steered_no_ai` | `true` | A mount steered by a player runs no AI on the server. |
| `native_effect_particle_rng` | `true` | Effect particles draw no random numbers on the server. |
| `native_poof_particles` | `true` | Death poof particles start ten times their velocity back, as in the current game (client). |
| `native_dismount_free_position` | `true` | A rider whose vehicle is gone or stands in a portal is moved to the nearest free spot. |
| `native_equipment_tick` | `true` | A lodestone compass held or worn by a mob or armor stand loses its target when the lodestone is gone. |
| `native_feeding_eat_sound` | `true` | Feeding a frog plays its eat sound; goats and sniffers play it twice, as in the current game. |
| `native_mount_rotation_snap` | `true` | A rider added to a horse, donkey, mule, camel or llama faces the mount's view direction at once. |
| `native_projectile_hit_test` | `true` | Thrown and hurting projectiles stop at the real impact point, their hit margin grows from 0 to 0.3 over the first ticks, and they hit the world border. |
| `native_path_budget` | `true` | The path-finder budget follows the follow range (spawn bonus, zombie bonus, NBT, /attribute), with a 16-block minimum path length. |
| `native_path_recompute` | `true` | A block update next to a mob that cannot update its path (mid-jump) delays the recompute instead of deleting the path. |
| `native_big_mob_paths` | `true` | Mobs wider than one block avoid diagonals past costly nodes and pay at most 4 next to danger, as in the current game. |
| `native_swim_paths` | `true` | Dolphins plan breaching nodes in the air just above water. |
| `native_move_control_liquid` | `true` | A mob that jumped steers again as soon as it is in water or lava. |
| `native_neighbour_path_types` | `true` | A path node is a water border only next to water itself, not next to any waterlogged block (NeoForge's fluid hook). Farm warning. |
| `native_waypoint_arrival` | `true` | Mobs reach a path node at its centre (node + 0.5) as in the current game, and every water-bound mob uses the 0.5 vertical tolerance. |
| `native_home_bias` | `true` | Restricted vanilla mobs (leashed mobs, wandering traders, elder guardians) bias random positions with fractional offsets; fleeing from the mob's own position picks a random direction; positions above the build limit are rejected. |
| `native_target_search_area` | `true` | Mobs look for non-player targets in a cube of their follow range and use their live follow range. Farm warning. |
| `native_village_walk_doors` | `true` | A zombie's navigation can open doors after its first village walk, as in the current game. |
| `native_panic_stops_path` | `true` | Vanilla brain mobs stop their current path when they start to panic. |
| `native_swim_stroll_restriction` | `true` | Swimming brain mobs pick random swim targets inside their leash or home restriction. |
| `native_temptation_memory` | `true` | is_tempted is erased after a temptation (not saved as false), and a saved false no longer blocks temptation. |
| `native_sensor_start_delay` | `true` | Every vanilla brain mob draws its sensors' start delays from its own random, as in the current game. |
| `native_villager_brain_refresh` | `true` | A villager's brain refresh (profession change, growing up) keeps only saved memories and restarts its sensors. |
| `native_respawn_keeps_modifiers` | `true` | Permanent attribute modifiers are kept when a player leaves the End through the exit portal. |
| `native_passenger_on_ground` | `true` | A player riding anything is never on the ground (no sweep attacks from a mount or boat). |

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
| `native_item_model_definitions` | `true` | Resource packs made for the current game work: item definitions (assets/<namespace>/items/*.json with model, condition, select, range_dispatch, composite, special and bundle models, tints and transformations) decide an item's look where one exists, and equipment assets (assets/<namespace>/equipment/*.json) dress armour, elytra, horse, wolf and llama armour and happy ghast harnesses. Items and equipment without them keep the 1.21.1 models and textures (client). |
| `native_graphics_options` | `true` | Current-game options and option screens: graphics preset, cutout leaves, vignette, weather radius, inactivity FPS limit, cursor changes, exclusive fullscreen, toggle attack/use, sprint window, invert mouse X, high-contrast block outline, with the current game's rows and section headers. |
| `native_chunk_fade` | `true` | Chunk sections fade in from the fog colour when they first appear (the current game's "Chunk Fade" option). |
| `native_texture_filtering` | `true` | Terrain textures are sampled like the current game (anti-aliased texel edges; RGSS and anisotropic filtering options). |
| `native_profile_head` | `true` | /fetchprofile shows the player's head in front of the name, as in the current game (clients with this add-on). |
| `native_debug_screen` | `true` | The F3 debug screen shows the current game's entries and layout. |
| `native_screens` | `true` | Container screens (layouts, labels, widgets) match the current game. |
| `native_item_tooltips` | `true` | Item tooltips as in the current game: every charged crossbow projectile with its details, container contents and "???????" on any item that carries them (not only shulker boxes), no author line on the five Mojang-signed paintings. |
| `native_elytra_wing_smoothing` | `true` | Elytra wings ease into their pose per game tick for every entity wearing one, as in the current game (1.21.1: per rendered frame for players, instantly for mobs). |
| `native_sound_engine` | `true` | Sound engine and subtitle overlay behave as in the current game. |
| `native_hand_animation` | `true` | First-person hand and item animations match the current game. |
| `native_block_entity_renderers` | `true` | Block-entity renderers (chests, bells, banners, sign text...) match the current game. |
| `native_menu_data` | `true` | Menus use the current game's server data: the smithing table's recipe-error flag, the stonecutter's recipe list (order and filtering, sent to clients with this add-on) and the mount saddle slot from the can_equip_saddle entity tag. |
| `native_world_options` | `true` | The current game's World Options screen (difficulty, in-world game rule editor, game mode, commands, restrictions); the server answers the game-rule query and set packets of clients with this add-on. |
| `native_ui_sounds` | `true` | The current game's UI sound category: button clicks, toasts and other interface sounds have their own volume slider, keep playing while paused, and the sliders play previews on the title screen. |
| `native_multiplayer_options` | `true` | The pause menu's Open to LAN button opens the current game's LAN options screen: LAN on/off (a published world can be closed again, other players are disconnected), port change, and game mode / commands for other players applied at once. |
| `native_dropped_items` | `true` | Dropped items float and stack by their model's real size, as in the current game: they hover 1/16 block above their lowest point, and flat items fan out by their own thickness while thicker models scatter. |

## `[native_engine]`

| Switch | Default | What it does |
|---|---|---|
| `native_clock_before_levels` | `true` | The overworld day time and the datapack and End clocks advance once per server tick after the tick functions and before any dimension ticks, as the current game's clock manager does (1.21.1 advanced the day time in the middle of the overworld tick). Sleeping then ends exactly on the wake-up time and sky darkening, daylight detectors and spawn light change on the native tick. FARM WARNING: day-time-driven clocks and daylight-detector timers run one tick earlier than in 1.21.1. |
| `native_players_always_tick` | `true` | Every player is ticked by its dimension, also when its chunk is not entity-ticking (spectators that generate no chunks, the tick after a teleport into a chunk that is not ticking yet). |
| `native_spawning_chunks` | `true` | The spawning-chunk loop of the current game: every chunk within 128 blocks of a player gains inhabited time (regional difficulty) even when it is only block-ticking, and the per-tick shuffle only covers those chunks. |
| `native_impulse_sync` | `true` | An entity pushed in a loaded chunk outside the simulation distance is sent to clients at once, as in the current game. |
| `native_item_spawn_random` | `true` | A dropped item's initial motion comes from the item's own random source, not the level's (random order only). |
| `native_blocklike_explosion_rules` | `true` | Armor stands, paintings, item frames and leash knots follow the current game's explosion rules: wind charges never move them, block-keeping explosions with mobGriefing off and explosions from an entity in water leave hanging entities alone, and with mobGriefing off no damage caused by a mob breaks them. FARM WARNING: item-frame and armor-stand displays survive creepers on servers with mobGriefing off. |
| `native_explosion_push` | `true` | Explosion knockback goes through each entity's push (wind charges are not moved, arrows stuck in a block stay put, hanging entities break, fixed item frames do not) and every pushed entity is synced to clients at once, as in the current game. |
| `native_explosion_redirects_projectiles` | `true` | An explosion that reaches a fireball or a wind charge makes the explosion's cause its owner (none for an unowned blast). |
| `native_explosion_centre_entity` | `true` | An entity exactly at an explosion's centre is still damaged (with no knockback), as in the current game. |
| `native_explosion_exposure_once` | `true` | Explosion knockback uses the exposure measured before the damage (a mob that teleports when hurt keeps it). |
| `native_explosion_fire_random` | `true` | Fire placed by explosions draws from the level's random source (random order only). |
| `native_projectile_border_hit` | `true` | Thrown items, fireballs, shulker bullets, llama spit, firework rockets and fishing hooks hit the world border instead of flying through it; a fishing hook bounces back. Ender pearls thrown at the border land inside it. |
| `native_portal_fall_reset` | `true` | A player falling through an end portal or end gateway (or a nether portal while players_nether_portal_default_delay is 0) has its fall distance reset, as in the current game. |
| `native_no_physics_collision_reset` | `true` | A no-physics move (spectators, returning tridents) clears the collision flags. |
| `native_border_clamp` | `true` | Positions clamped to the world border (nether portal exits) use the current game's 0.00001-block margin instead of one block. |
| `native_border_previous_tick_bounds` | `true` | A world border moving in ticks reports last tick's bounds (collision, damage, warnings), one tick behind its size, as natively. |
| `native_dragon_part_lookups` | `true` | Entity searches list an ender dragon's parts right after the dragon (only when the dragon itself matches) and never return the parts of the excluded dragon, as in the current game (selectors with limit= and type=). |
| `native_particle_position_context` | `true` | Particles collide with blocks as seen from their own height (they pass under scaffolding tops), as in the current game. |
| `native_equip_events` | `true` | Saddles and harnesses give the equip vibration (not unequip), and saddling or unsaddling a mount through its inventory or a dispenser vibrates, as in the current game. |
| `native_jukebox_removal_stop` | `true` | A jukebox that is removed or unloaded stops its song and tells allays it stopped, as in the current game. |
| `native_client_move_authority` | `true` | Client side only: entities the client does not control (items, orbs, falling blocks) keep their velocity on collisions, skip fall checks and keep their on-ground state on purely sideways moves between server updates, as in the current game. |

## `[native_data_code]`

| Switch | Default | What it does |
|---|---|---|
| `native_stepping_on_ground` | `true` | stepping_on predicates only match an entity that is on the ground (Light as a Rabbit while sinking in powder snow does not count). |
| `native_grant_everything_quiet` | `true` | /advancement grant <targets> everything shows no toasts. |
| `native_award_order` | `true` | Advancements completed by the same event are awarded in the current game's fixed order (by advancement and criterion). |
| `native_inventory_slot_count` | `true` | inventory_changed counts the player's body and saddle slots as empty slots (43 slots). |
| `native_explosion_fall_trigger` | `true` | fall_after_explosion uses the last explosion's own impact point and cause, consumed by the next fall. |
| `native_reward_luck` | `true` | Advancement reward loot is rolled without the player's luck. |
| `native_effects_changed_batch` | `true` | Removing several effects at once (milk, totems, death) fires effects_changed once, after all are removed. |
| `native_cube_mob_predicate` | `true` | The native cube_mob entity predicate also matches sulfur cubes. |
| `native_smelt_stack_cap` | `true` | The furnace_smelt loot function caps its result at the item's max stack size. |
| `native_enchant_randomly_compat` | `true` | enchant_randomly with only_compatible finds no enchantment for an enchanted book. |
| `native_recipe_format` | `true` | Recipes in the current game's JSON format load (string ingredients, optional smithing slots, files starting with _, data-driven special recipes). |
| `native_recipe_order` | `true` | When several recipes match, the one with the smallest id wins, as in the current game. |
| `native_empty_tag_ingredients` | `true` | A recipe ingredient whose tag is empty matches nothing (not a barrier). |
| `native_recipe_command_count` | `true` | /recipe give and take report the number of recipe book entries, as in the current game. |
| `native_special_recipe_fields` | `true` | Special recipes in the current game's format (fireworks, book cloning, map extending, banner duplicate, shield decoration, decorated pot) use their data-driven fields, as in the current game. |
| `native_recipe_notifications` | `true` | show_notification: false hides the unlock toast for every recipe type (clients with this mod), as in the current game. |
| `native_input_predicate` | `true` | The player input predicate tests the keys the client reports (clients with this mod), as in the current game. |
| `native_worldgen_config_fields` | `true` | Worldgen feature fields of the current game are honoured: huge mushroom can_place_on, lake predicates, large dripstone replaceable_blocks, root system level test, block lists written inline, geode invalid_blocks. |
| `native_chunk_tracking_shape` | `true` | Players are sent the chunks of the current game's view circle (one more ring on the diagonals). |
| `native_code_of_conduct` | `true` | Dedicated servers read enable-code-of-conduct and the codeofconduct folder; players with this mod must acknowledge the text, as in the current game. |
| `native_chunk_batch_clamp` | `true` | Extra chunk batch acknowledgements cannot drive the unacknowledged batch count below zero. |
| `native_rcon_output` | `false` | RCON replies join messages without a newline, as in the current game. Off by default: NeoForge's newline fixes multi-line replies. |
| `native_interact_reach` | `true` | Entity right-clicks are accepted up to the interaction range + 3 blocks, as in the current game. |
| `native_hardcore_spectator_rule` | `true` | Respawning as a hardcore spectator leaves spectatorsGenerateChunks alone, as in the current game. |
| `native_spam_throttle` | `true` | Chat and command spam are counted separately, kick at the threshold, never on singleplayer/LAN, and dedicated servers read chat-spam-threshold-seconds and command-spam-threshold-seconds, as in the current game. |
| `native_idle_activity` | `true` | player-idle-timeout counts movement and key input as activity and never kicks a player watching the end credits. |
| `native_build_messages` | `true` | Action-bar messages for spawn protection and the minimum build height, as in the current game. |
| `native_move_checks` | `true` | Player and vehicle move checks as in the current game: block shapes tested at the old height, the vehicle rejection rule, and the head turn applied while a teleport is pending. |
| `native_tab_list` | `true` | Tab list: players without a score show no score, as in the current game. |
| `native_tab_hat` | `true` | Tab list faces show the hat layer of players that are not loaded nearby (both sides with this mod). |
| `native_full_velocity_sync` | `true` | Entity speeds above 3.9 blocks per tick reach clients with this mod in full, as in the current game. |
| `native_commands_with_hidden_chat` | `true` | Commands run while the player's chat is set to Hidden; only chat messages are refused, as in the current game. |
| `native_book_packet_limits` | `true` | Book edit packets with pages over 1024 characters, more than 100 pages or titles over 32 characters disconnect the sender. |
| `native_block_prediction_teleport` | `true` | A refused block break or placement made before a teleport does not move the player back (client). |
| `native_chat_restrictions` | `true` | Chat restrictions as in the current game (client): the chat opens while hidden, client messages stay visible, red hints under the input, a restriction prompt, and the chat delay pauses with the game. |

## `[native_render]`

| Switch | Default | What it does |
|---|---|---|
| `native_particle_cap` | `true` | Near the 16384-particle cap new particles are thinned out and the old ones stay (1.21.1 drops the oldest instead). |
| `native_block_variant_pick` | `true` | Random block-model variants (grass, stone, sand rotations...) are picked like the current game, so each position shows the same variant as there. |
| `native_smooth_lighting` | `true` | Smooth lighting samples and blends the neighbouring light like the current game (NeoForge's MC-43968 sampling replaced, no dark seams next to unlit neighbours). |
| `native_atlas_mipmaps` | `true` | Only block textures are mipmapped, as in the current game: chests, beds, signs, banners, shields, shulker boxes, decorated pots, armour trims and item textures stay sharp at a distance. |
| `native_mipmaps` | `true` | Mipmaps are made with the current game's per-texture strategies (dense distant leaves, flowers, grass and glass, dark leaf holes, linear colour averaging) and its texture metadata (built-in resource pack). |
| `native_glint_scale` | `true` | Enchanted shields and tridents (held and thrown) shimmer with the current game's glint size and texture. |
| `native_entity_shadows` | `true` | Entity shadows reach as far down as in the current game (one block less of fade below the entity). |
| `native_fire_overlay_light` | `true` | The flames on a burning entity keep the sky light at its position, as in the current game. |
| `native_tnt_render` | `true` | Primed TNT and TNT minecarts flash on the current game's smooth fuse, and a swelling TNT minecart block stays centred. |
| `native_crossed_arms_item` | `true` | The item held in crossed arms (villagers, wandering traders, witches) sits where the current game draws it. |
| `native_stuck_items` | `true` | Arrows and bee stingers stuck in players are placed like the current game (body parts only, stingers on the skin) and stingers use the current game's model. |
| `native_particle_colours` | `true` | Glow squid ink and panda sneeze particles have the current game's colours. |
| `native_entity_culling` | `true` | Entities are culled like the current game: leashed mobs stay drawn while their holder is in view, thrown tridents and minecarts use the current game's culling boxes, and new thrown items, eyes of ender and wind charges are hidden by their distance to the camera, not to the player. |
| `native_clock_dimension` | `true` | A clock shows the time only in the overworld; in other dimensions it spins, as in the current game. |
| `native_dragon_death` | `true` | The dying ender dragon dissolves smoothly in the current game's pixel order, without the red hurt flash. |

## `[native_data_formats]`

| Switch | Default | What it does |
|---|---|---|
| `native_cauldron_interactions` | `true` | A lava or powder snow bucket does nothing on a cauldron with water above it, and dye washing in a water cauldron follows the #cauldron_can_remove_dye item tag, as in the current game. |
| `native_flint_dispense` | `true` | A dispensed flint and steel that has nothing to light still counts as used: it loses durability and the dispenser clicks as on success, as in the current game. |
| `native_spawn_egg_dispense` | `true` | A dispensed spawn egg that spawns nothing (monsters on Peaceful) is kept, with no entity-place vibration; eggs of mod mobs dispense like vanilla eggs (click and smoke), as in the current game. |
| `native_nbt_text` | `true` | nbt text components show highlighted SNBT (plain: true for unstyled SNBT) and interpret: true decodes the NBT value itself, as in the current game. |
| `native_text_component_validation` | `true` | Text components with an invalid selector, NBT path or block position fail to load (a command error) instead of showing nothing, as in the current game. |
| `native_stat_time_suffix` | `true` | Time statistics between 30 seconds and 30 minutes read "min", not "m", as in the current game. |
| `native_pack_metadata` | `true` | Data and resource packs written for the current game load: pack.mcmeta min_format/max_format, a description-only pack section, and overlays with min_format/max_format. |
| `native_fixed_biome_locate_y` | `true` | /locate biome in a single-biome world clamps the reported height to the build range, as in the current game. |
| `native_charged_projectile_contents` | `true` | Loot functions that set a crossbow's charged projectiles drop empty stacks (at most 1024 kept), as in the current game. |
| `native_flat_layer_block` | `true` | A superflat layer must name an existing block, as in the current game (1.21.1 turned a missing or unknown block into air). |
| `native_object_text_render` | `true` | Object text components draw inline like the current game: an atlas sprite or a player head (with its hat layer) at glyph size, in place of their fallback text (client). |
| `native_resource_or_id_arguments` | `true` | Loot table, item modifier, predicate and dialog arguments read an id before inline data, and an unknown id fails while the command is parsed with "Can't find element", as in the current game. |
| `native_suggestion_matching` | `true` | Command suggestions also match after each '/' of an id ("mine" finds story/mine_stone), as in the current game. |
| `native_dragon_breath_power` | `true` | The dragon_breath particle has the current game's power option (dragon_breath{power:2}): it is kept in commands and area effect clouds and scales the particle's speed on clients with this add-on. |
| `native_density_function_types` | `true` | A density function of the removed weird_scaled_sampler type fails to load from a world or server datapack, as in the current game. The game's own worldgen data and mods keep using it. |
