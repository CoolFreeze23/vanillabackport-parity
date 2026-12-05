package com.coolfreeze23.vbparity.spawn;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Cat;
import net.minecraft.world.entity.animal.CatVariant;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.monster.ZombieVillager;
import net.minecraft.world.entity.npc.CatSpawner;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LocalMobCapCalculator;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeGenerationSettings;
import net.minecraft.world.level.biome.BiomeSpecialEffects;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Engine-level natural spawning, conversion, game-rule and witch-hut-cat behaviour of native 26.2. */
@GameTestHolder("vbparity")
@PrefixGameTestTemplate(false)
public class SpawnEngineGameTests {
    private static final String T = "mayhem_small";

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }

    /** Runs {@code body} with a parity switch set to {@code value}, then restores it. */
    private static <R> R withSwitch(ModConfigSpec.BooleanValue sw, boolean value, java.util.function.Supplier<R> body) {
        boolean previous = sw.get();
        sw.set(value);
        try {
            return body.get();
        } finally {
            sw.set(previous);
        }
    }

    private static <R> R withDifficulty(MinecraftServer server, Difficulty difficulty, java.util.function.Supplier<R> body) {
        Difficulty previous = server.getWorldData().getDifficulty();
        server.setDifficulty(difficulty, true);
        try {
            return body.get();
        } finally {
            server.setDifficulty(previous, true);
        }
    }

    private static <R> R withBooleanRule(MinecraftServer server, GameRules.BooleanValue rule, boolean value, java.util.function.Supplier<R> body) {
        boolean previous = rule.get();
        rule.set(value, server);
        try {
            return body.get();
        } finally {
            rule.set(previous, server);
        }
    }

    /** A random source that records every int bound it is asked for and returns fixed floats when asked. */
    private static final class RecordingRandom extends LegacyRandomSource {
        final List<Integer> intBounds = new ArrayList<>();
        final float fixedFloat;

        RecordingRandom(long seed, float fixedFloat) {
            super(seed);
            this.fixedFloat = fixedFloat;
        }

        @Override
        public int nextInt(int bound) {
            this.intBounds.add(bound);
            return super.nextInt(bound);
        }

        @Override
        public float nextFloat() {
            return this.fixedFloat >= 0.0F ? this.fixedFloat : super.nextFloat();
        }
    }

    private static void setEntityRandom(Entity entity, RandomSource random) {
        try {
            Field field = Entity.class.getDeclaredField("random");
            field.setAccessible(true);
            field.set(entity, random);
        } catch (ReflectiveOperationException e) {
            throw new GameTestAssertException("reflection: " + e);
        }
    }

    // ---------------------------------------------------------------- SPAWN-15

    /** A local cap that always has room, so only the global cap decides. */
    private static final class OpenLocalCap extends LocalMobCapCalculator {
        OpenLocalCap(ServerLevel level) {
            super(level.getChunkSource().chunkMap);
        }

        @Override
        public void addMob(ChunkPos pos, MobCategory category) {
        }

        @Override
        public boolean canSpawn(MobCategory category, ChunkPos pos) {
            return true;
        }
    }

    private static boolean canSpawnForCategory(NaturalSpawner.SpawnState state, MobCategory category, ChunkPos pos) {
        try {
            Method m = NaturalSpawner.SpawnState.class.getDeclaredMethod("canSpawnForCategory", MobCategory.class, ChunkPos.class);
            m.setAccessible(true);
            return (boolean) m.invoke(state, category, pos);
        } catch (ReflectiveOperationException e) {
            throw new GameTestAssertException("reflection: " + e);
        }
    }

    private static void afterSpawn(NaturalSpawner.SpawnState state, Mob mob, ChunkAccess chunk) {
        try {
            Method m = NaturalSpawner.SpawnState.class.getDeclaredMethod("afterSpawn", Mob.class, ChunkAccess.class);
            m.setAccessible(true);
            m.invoke(state, mob, chunk);
        } catch (ReflectiveOperationException e) {
            throw new GameTestAssertException("reflection: " + e);
        }
    }

    /** Cap 70 × 5 / 289 = 1 monster; the state starts empty, then one monster spawns during the tick. */
    private static boolean monsterAllowedAfterOneSpawn(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        NaturalSpawner.SpawnState state = NaturalSpawner.createState(5, List.of(), (pos, consumer) -> {
        }, new OpenLocalCap(level));
        BlockPos at = helper.absolutePos(new BlockPos(2, 2, 2));
        ChunkPos chunkPos = new ChunkPos(at);
        check(canSpawnForCategory(state, MobCategory.MONSTER, chunkPos), "test setup: an empty state refuses monsters");
        Zombie zombie = EntityType.ZOMBIE.create(level);
        zombie.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0.0F, 0.0F);
        afterSpawn(state, zombie, level.getChunk(at));
        check(state.getMobCategoryCounts().getInt(MobCategory.MONSTER) == 1, "test setup: afterSpawn did not count the monster");
        return canSpawnForCategory(state, MobCategory.MONSTER, chunkPos);
    }

    /**
     * SPAWN-15: native checks the global cap once per tick, from the counts at tick start, then only the local cap per
     * chunk; 1.21.1 stops as soon as the running count reaches the global cap. A state that starts at the cap refuses
     * in both.
     */
    @GameTest(template = T)
    public static void spawn_mob_cap_global_once_per_tick(GameTestHelper helper) {
        check(withSwitch(ParityConfig.NATIVE_MOB_CAP, true, () -> monsterAllowedAfterOneSpawn(helper)),
            "the global monster cap was re-checked mid-tick (native: once per tick)");
        check(!withSwitch(ParityConfig.NATIVE_MOB_CAP, false, () -> monsterAllowedAfterOneSpawn(helper)),
            "switch off: the 1.21.1 running global cap should refuse");
        NaturalSpawner.SpawnState full = NaturalSpawner.createState(4, List.of(), (pos, consumer) -> {
        }, new OpenLocalCap(helper.getLevel()));
        check(!canSpawnForCategory(full, MobCategory.MONSTER, new ChunkPos(helper.absolutePos(BlockPos.ZERO))),
            "a state whose global monster cap is 0 still allowed monsters");
        helper.succeed();
    }

    // ---------------------------------------------------------------- SPAWN-16

    /** A biome with one creature entry and a creature probability of 0: 1.21.1 draws exactly one float, spawns nothing. */
    private static Holder<Biome> creatureBiome() {
        MobSpawnSettings spawns = new MobSpawnSettings.Builder()
            .creatureGenerationProbability(0.0F)
            .addSpawn(MobCategory.CREATURE, new MobSpawnSettings.SpawnerData(EntityType.PIG, 1, 1, 1))
            .build();
        Biome biome = new Biome.BiomeBuilder()
            .hasPrecipitation(false)
            .temperature(0.5F)
            .downfall(0.5F)
            .specialEffects(new BiomeSpecialEffects.Builder().fogColor(0).waterColor(0).waterFogColor(0).skyColor(0).build())
            .mobSpawnSettings(spawns)
            .generationSettings(BiomeGenerationSettings.EMPTY)
            .build();
        return Holder.direct(biome);
    }

    private static boolean chunkGenerationDraws(GameTestHelper helper) {
        RandomSource random = RandomSource.create(1234L);
        long untouched = RandomSource.create(1234L).nextLong();
        NaturalSpawner.spawnMobsForChunkGeneration(helper.getLevel(), creatureBiome(), new ChunkPos(helper.absolutePos(BlockPos.ZERO)), random);
        return random.nextLong() != untouched;
    }

    /** SPAWN-16: native chunk-generation creature spawns run only while doMobSpawning (spawn_mobs) is on. */
    @GameTest(template = T)
    public static void spawn_chunk_generation_needs_do_mob_spawning(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        GameRules.BooleanValue rule = helper.getLevel().getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING);
        check(!withBooleanRule(server, rule, false, () -> withSwitch(ParityConfig.NATIVE_CHUNK_GENERATION_SPAWNS, true, () -> chunkGenerationDraws(helper))),
            "chunk-generation spawning ran with doMobSpawning off");
        check(withBooleanRule(server, rule, true, () -> withSwitch(ParityConfig.NATIVE_CHUNK_GENERATION_SPAWNS, true, () -> chunkGenerationDraws(helper))),
            "test setup: chunk-generation spawning did not run with doMobSpawning on");
        check(withBooleanRule(server, rule, false, () -> withSwitch(ParityConfig.NATIVE_CHUNK_GENERATION_SPAWNS, false, () -> chunkGenerationDraws(helper))),
            "switch off: 1.21.1 chunk-generation spawning should ignore doMobSpawning");
        helper.succeed();
    }

    // ---------------------------------------------------------------- SPAWN-13

    /** The marked helmet the villager wears, so a helmet the conversion rolls itself never counts as the villager's. */
    private static ItemStack markedHelmet() {
        ItemStack helmet = new ItemStack(Items.LEATHER_HELMET);
        helmet.set(DataComponents.CUSTOM_NAME, Component.literal("villager helmet"));
        return helmet;
    }

    private static boolean isMarkedHelmet(ItemStack stack) {
        return ItemStack.isSameItemSameComponents(stack, markedHelmet());
    }

    /**
     * Converts a named villager wearing the marked helmet and returns the zombie villager made from it, found by its
     * name (conversion keeps the custom name), after clearing any other zombie villager from the area.
     */
    private static ZombieVillager convert(GameTestHelper helper, String name) {
        ServerLevel level = helper.getLevel();
        AABB area = new AABB(helper.absolutePos(new BlockPos(2, 2, 2))).inflate(4.0);
        level.getEntitiesOfClass(ZombieVillager.class, area).forEach(Entity::discard);
        Villager villager = helper.spawn(EntityType.VILLAGER, new BlockPos(2, 2, 2));
        villager.setCustomName(Component.literal(name));
        villager.setItemSlot(EquipmentSlot.HEAD, markedHelmet());
        villager.setDropChance(EquipmentSlot.HEAD, 0.5F);
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(1, 2, 1));
        withDifficulty(level.getServer(), Difficulty.HARD, () -> zombie.killedEntity(level, villager));
        zombie.discard();
        List<ZombieVillager> converted = level.getEntitiesOfClass(ZombieVillager.class, area,
            zv -> zv.getCustomName() != null && name.equals(zv.getCustomName().getString()));
        check(converted.size() == 1, "test setup: expected one zombie villager converted from " + name + ", found " + converted.size());
        return converted.get(0);
    }

    /**
     * SPAWN-13: native conversion keeps the villager's equipment and loot pickup (ConversionParams.single(v, true, true))
     * and makes no equipment roll.
     */
    @GameTest(template = T)
    public static void spawn_zombie_villager_conversion_no_equipment_roll(GameTestHelper helper) {
        ZombieVillager zv = withSwitch(ParityConfig.NATIVE_ZOMBIE_VILLAGER_CONVERSION, true, () -> convert(helper, "native conversion"));
        check(isMarkedHelmet(zv.getItemBySlot(EquipmentSlot.HEAD)), "the villager's helmet was not kept: " + zv.getItemBySlot(EquipmentSlot.HEAD));
        check(zv.canPickUpLoot(), "a converted zombie villager cannot pick up loot (native keeps the villager's true)");
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            if (slot != EquipmentSlot.HEAD) {
                check(zv.getItemBySlot(slot).isEmpty(), "conversion rolled equipment in " + slot + ": " + zv.getItemBySlot(slot));
            }
        }
        zv.discard();
        ZombieVillager old = withSwitch(ParityConfig.NATIVE_ZOMBIE_VILLAGER_CONVERSION, false, () -> convert(helper, "1.21.1 conversion"));
        check(!isMarkedHelmet(old.getItemBySlot(EquipmentSlot.HEAD)), "switch off: 1.21.1 conversion should drop the villager's inventory");
        old.discard();
        helper.succeed();
    }

    // ---------------------------------------------------------------- spawn_monsters (AI-CRK-D2)

    /** Hurts a zombie whose reinforcement chance is 1; returns whether the 50-try placement loop ran (nextInt(34) draws). */
    private static boolean reinforcementLoopRuns(GameTestHelper helper, EntityType<? extends Zombie> type, boolean spawnMonsters, List<Zombie> created) {
        ServerLevel level = helper.getLevel();
        MinecraftServer server = level.getServer();
        GameRules.BooleanValue rule = SpawnMonstersRule.rule(level.getGameRules());
        check(rule != null, "the spawn_monsters game rule is not registered");
        Zombie zombie = helper.spawn(type, new BlockPos(2, 2, 2));
        zombie.getAttribute(Attributes.SPAWN_REINFORCEMENTS_CHANCE).setBaseValue(1.0);
        zombie.setTarget(helper.spawn(EntityType.PIG, new BlockPos(3, 2, 3)));
        RecordingRandom random = new RecordingRandom(7L, 0.0F);
        setEntityRandom(zombie, random);
        GameRules.BooleanValue doMobSpawning = level.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING);
        withDifficulty(server, Difficulty.HARD, () -> withBooleanRule(server, doMobSpawning, true,
            () -> withBooleanRule(server, rule, spawnMonsters, () -> zombie.hurt(level.damageSources().generic(), 1.0F))));
        if (zombie instanceof ZombieReinforcementAccess access && access.vbp$lastReinforcement() != null) {
            created.add(access.vbp$lastReinforcement());
        }
        zombie.discard();
        return random.intBounds.contains(34);
    }

    /** Native spawn_monsters: registered (spawning, default true) and ANDed into doMobSpawning where native uses isSpawningMonsters(). */
    @GameTest(template = T)
    public static void spawn_monsters_rule_blocks_reinforcements(GameTestHelper helper) {
        GameRules.BooleanValue rule = SpawnMonstersRule.rule(helper.getLevel().getGameRules());
        check(rule != null, "the spawn_monsters game rule is not registered");
        check(new GameRules().getBoolean(new GameRules.Key<>(SpawnMonstersRule.ID, GameRules.Category.SPAWNING)), "spawn_monsters must default to true");
        List<Zombie> created = new ArrayList<>();
        check(reinforcementLoopRuns(helper, EntityType.ZOMBIE, true, created), "test setup: reinforcements did not run with spawn_monsters on");
        check(!withSwitch(ParityConfig.NATIVE_GAMERULES, true, () -> reinforcementLoopRuns(helper, EntityType.ZOMBIE, false, created)),
            "zombie reinforcements ran with spawn_monsters off");
        check(withSwitch(ParityConfig.NATIVE_GAMERULES, false, () -> reinforcementLoopRuns(helper, EntityType.ZOMBIE, false, created)),
            "switch off: spawn_monsters should not matter");
        helper.succeed();
    }

    // ---------------------------------------------------------------- N1, N2, N4, N5

    /** N2: native reinforcements are the caller's own type (husks call husks); 1.21.1 always makes a plain zombie. */
    @GameTest(template = T)
    public static void spawn_reinforcement_is_callers_type(GameTestHelper helper) {
        List<Zombie> created = new ArrayList<>();
        withSwitch(ParityConfig.NATIVE_SPAWN_DETAILS, true, () -> reinforcementLoopRuns(helper, EntityType.HUSK, true, created));
        check(created.size() == 1 && created.get(0) instanceof Husk, "a husk called a " + (created.isEmpty() ? "nothing" : created.get(0).getType()));
        created.clear();
        withSwitch(ParityConfig.NATIVE_SPAWN_DETAILS, false, () -> reinforcementLoopRuns(helper, EntityType.HUSK, true, created));
        check(created.size() == 1 && created.get(0).getType() == EntityType.ZOMBIE, "switch off: 1.21.1 reinforcements should be plain zombies");
        helper.succeed();
    }

    private static Zombie leader(GameTestHelper helper, MobSpawnType reason) {
        ServerLevel level = helper.getLevel();
        Zombie zombie = EntityType.ZOMBIE.create(level);
        BlockPos at = helper.absolutePos(new BlockPos(2, 2, 2));
        zombie.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0.0F, 0.0F);
        setEntityRandom(zombie, new RecordingRandom(11L, 0.0F)); // every entity float 0: the leader roll passes
        DifficultyInstance hard = new DifficultyInstance(Difficulty.HARD, 10_000_000L, 10_000_000L, 1.0F);
        check(hard.getSpecialMultiplier() > 0.0F, "test setup: special multiplier 0");
        zombie.finalizeSpawn(level, hard, reason, new Zombie.ZombieGroupData(false, false));
        return zombie;
    }

    /** N1: native heals a leader zombie to its new maximum health (not for conversions). */
    @GameTest(template = T)
    public static void spawn_leader_zombie_full_health(GameTestHelper helper) {
        Zombie natural = withSwitch(ParityConfig.NATIVE_SPAWN_DETAILS, true, () -> leader(helper, MobSpawnType.NATURAL));
        check(natural.getMaxHealth() > 20.0F, "test setup: the zombie did not become a leader");
        check(natural.getHealth() == natural.getMaxHealth(), "leader zombie health " + natural.getHealth() + " of " + natural.getMaxHealth());
        Zombie conversion = withSwitch(ParityConfig.NATIVE_SPAWN_DETAILS, true, () -> leader(helper, MobSpawnType.CONVERSION));
        check(conversion.getHealth() == 20.0F, "a converted leader was healed: " + conversion.getHealth());
        Zombie old = withSwitch(ParityConfig.NATIVE_SPAWN_DETAILS, false, () -> leader(helper, MobSpawnType.NATURAL));
        check(old.getHealth() == 20.0F, "switch off: 1.21.1 leaders keep 20 health");
        natural.discard();
        conversion.discard();
        old.discard();
        helper.succeed();
    }

    /** N4: native Mob.checkMobSpawnRules skips the block-below test for trial spawners too (EntitySpawnReason.isSpawner). */
    @GameTest(template = T)
    public static void spawn_trial_spawner_skips_block_check(GameTestHelper helper) {
        helper.setBlock(new BlockPos(2, 1, 2), Blocks.GLASS);
        BlockPos pos = helper.absolutePos(new BlockPos(2, 2, 2));
        ServerLevel level = helper.getLevel();
        RandomSource random = RandomSource.create(1L);
        check(!Mob.checkMobSpawnRules(EntityType.ZOMBIE, level, MobSpawnType.NATURAL, pos, random), "test setup: glass is a valid spawn block");
        check(Mob.checkMobSpawnRules(EntityType.ZOMBIE, level, MobSpawnType.SPAWNER, pos, random), "test setup: spawners check the block");
        check(withSwitch(ParityConfig.NATIVE_SPAWN_DETAILS, true, () -> Mob.checkMobSpawnRules(EntityType.ZOMBIE, level, MobSpawnType.TRIAL_SPAWNER, pos, random)),
            "a trial spawner still checks the block below");
        check(!withSwitch(ParityConfig.NATIVE_SPAWN_DETAILS, false, () -> Mob.checkMobSpawnRules(EntityType.ZOMBIE, level, MobSpawnType.TRIAL_SPAWNER, pos, random)),
            "switch off: 1.21.1 trial spawners check the block below");
        helper.succeed();
    }

    private static boolean rightDistance(ServerLevel level, BlockPos pos) {
        try {
            Method m = NaturalSpawner.class.getDeclaredMethod("isRightDistanceToPlayerAndSpawnPoint", ServerLevel.class, ChunkAccess.class,
                BlockPos.MutableBlockPos.class, double.class);
            m.setAccessible(true);
            ChunkAccess chunk = level.getChunk(pos.getX() >> 4, pos.getZ() >> 4, ChunkStatus.EMPTY, true);
            return (boolean) m.invoke(null, level, chunk, pos.mutable(), 10_000.0);
        } catch (ReflectiveOperationException e) {
            throw new GameTestAssertException("reflection: " + e);
        }
    }

    /** N5: native keeps natural spawns away from the world spawn only in the world spawn's dimension (the overworld). */
    @GameTest(template = T)
    public static void spawn_point_distance_only_in_overworld(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        ServerLevel nether = server.getLevel(Level.NETHER);
        check(nether != null, "test setup: no nether");
        BlockPos spawn = server.overworld().getSharedSpawnPos();
        check(!rightDistance(server.overworld(), spawn), "test setup: the overworld world spawn was not protected");
        check(withSwitch(ParityConfig.NATIVE_SPAWN_DETAILS, true, () -> rightDistance(nether, spawn)),
            "nether spawns were kept away from the overworld world spawn coordinates");
        check(!withSwitch(ParityConfig.NATIVE_SPAWN_DETAILS, false, () -> rightDistance(nether, spawn)),
            "switch off: 1.21.1 applies the spawn coordinates in every dimension");
        helper.succeed();
    }

    // ---------------------------------------------------------------- VARIANTS-21

    private static int spawnInHut(CatSpawner spawner, ServerLevel level, BlockPos pos) {
        try {
            Method m = CatSpawner.class.getDeclaredMethod("spawnInHut", ServerLevel.class, BlockPos.class);
            m.setAccessible(true);
            return (int) m.invoke(spawner, level, pos);
        } catch (ReflectiveOperationException e) {
            throw new GameTestAssertException("reflection: " + e);
        }
    }

    /** Spawns {@code n} hut cats through CatSpawner; returns how many were all black; every one must be persistent. */
    private static int blackHutCats(GameTestHelper helper, BlockPos inside, int n) {
        ServerLevel level = helper.getLevel();
        CatSpawner spawner = new CatSpawner();
        int black = 0;
        for (int i = 0; i < n; i++) {
            check(spawnInHut(spawner, level, inside) == 1, "test setup: the hut refused a cat (another cat within 16?)");
            List<Cat> cats = level.getEntitiesOfClass(Cat.class, new AABB(inside).inflate(1.0));
            check(cats.size() == 1, "test setup: expected one hut cat, found " + cats.size());
            Cat cat = cats.get(0);
            check(cat.isPersistenceRequired(), "a CatSpawner hut cat is not persistent");
            check(cat.blockPosition().equals(inside), "the hut cat is not at the spawn position: " + cat.blockPosition());
            if (cat.getVariant().is(CatVariant.ALL_BLACK)) {
                black++;
            }
            cat.discard();
        }
        return black;
    }

    /** VARIANTS-21: native hut cats are random breeds (MC-147659: the breed is picked at 0,0,0) but persistent. */
    @GameTest(template = T, timeoutTicks = 200)
    public static void spawn_witch_hut_cats_random_breed(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Structure hut = level.registryAccess().registryOrThrow(Registries.STRUCTURE).getOrThrow(BuiltinStructures.SWAMP_HUT);
        BlockPos origin = helper.absolutePos(new BlockPos(2, 1, 2));
        ChunkPos chunkPos = new ChunkPos(origin);
        ServerChunkCache source = level.getChunkSource();
        StructureStart start = hut.generate(level.registryAccess(), source.getGenerator(), source.getGenerator().getBiomeSource(), source.randomState(),
            level.getStructureManager(), level.getSeed(), chunkPos, 0, level, biome -> true);
        check(start.isValid(), "test setup: no swamp hut start");
        LevelChunk chunk = level.getChunk(chunkPos.x, chunkPos.z);
        Map<Structure, StructureStart> starts = new HashMap<>(chunk.getAllStarts());
        Map<Structure, LongSet> references = new HashMap<>();
        chunk.getAllReferences().forEach((structure, set) -> references.put(structure, new LongOpenHashSet(set)));
        try {
            chunk.setStartForStructure(hut, start);
            chunk.addReferenceForStructure(hut, chunkPos.toLong());
            BlockPos inside = start.getBoundingBox().getCenter();
            int n = 16;
            int nativeBlack = withSwitch(ParityConfig.NATIVE_WITCH_HUT_CATS, true, () -> blackHutCats(helper, inside, n));
            check(nativeBlack < n, "every witch-hut cat was all black (native picks a random breed)");
            int oldBlack = withSwitch(ParityConfig.NATIVE_WITCH_HUT_CATS, false, () -> blackHutCats(helper, inside, n));
            check(oldBlack == n, "switch off: NeoForge's fix should make every hut cat all black, got " + oldBlack + "/" + n);
        } finally {
            chunk.setAllStarts(starts);
            chunk.setAllReferences(references);
        }
        helper.succeed();
    }
}
