package com.coolfreeze23.vbparity.hostile;

import com.coolfreeze23.vbparity.village.OminousBanners;
import static com.coolfreeze23.vbparity.hostile.HostileTestUtil.call;
import static com.coolfreeze23.vbparity.hostile.HostileTestUtil.check;
import static com.coolfreeze23.vbparity.hostile.HostileTestUtil.get;
import static com.coolfreeze23.vbparity.hostile.HostileTestUtil.overrides;
import static com.coolfreeze23.vbparity.hostile.HostileTestUtil.proxy;
import static com.coolfreeze23.vbparity.hostile.HostileTestUtil.set;
import static com.coolfreeze23.vbparity.hostile.HostileTestUtil.sw;
import static com.coolfreeze23.vbparity.hostile.HostileTestUtil.types;
import static com.coolfreeze23.vbparity.hostile.HostileTestUtil.withDifficulty;
import static com.coolfreeze23.vbparity.hostile.HostileTestUtil.withRule;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import java.util.List;
import java.util.Optional;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.SwellGoal;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.CaveSpider;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.monster.Endermite;
import net.minecraft.world.entity.monster.Evoker;
import net.minecraft.world.entity.monster.Ghast;
import net.minecraft.world.entity.monster.Phantom;
import net.minecraft.world.entity.monster.Pillager;
import net.minecraft.world.entity.monster.Ravager;
import net.minecraft.world.entity.monster.Shulker;
import net.minecraft.world.entity.monster.Silverfish;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.entity.monster.Vex;
import net.minecraft.world.entity.monster.Witch;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.monster.breeze.Breeze;
import net.minecraft.world.entity.monster.breeze.LongJump;
import net.minecraft.world.entity.monster.breeze.Shoot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ShulkerBullet;
import net.minecraft.world.entity.projectile.ThrownPotion;
import net.minecraft.world.entity.projectile.windcharge.BreezeWindCharge;
import net.minecraft.world.entity.raid.Raid;
import net.minecraft.world.entity.raid.Raider;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.PatrolSpawner;
import net.minecraft.world.level.levelgen.PhantomSpawner;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Hostile mobs as in the current game (findings vanilla-hostile.md): each case with its switch on and off. */
@GameTestHolder("vbparity")
@PrefixGameTestTemplate(false)
public class HostileGameTests {
    private static final String T = "mayhem_small";
    private static final String BIG = "ghast_big";

    private static void clear(GameTestHelper h, int x0, int y0, int z0, int x1, int y1, int z1) {
        for (int x = x0; x <= x1; x++) {
            for (int y = y0; y <= y1; y++) {
                for (int z = z0; z <= z1; z++) {
                    h.setBlock(new BlockPos(x, y, z), Blocks.AIR);
                }
            }
        }
    }

    private static <E extends Entity> List<E> around(GameTestHelper h, Class<E> type, Vec3 center, double r) {
        return h.getLevel().getEntitiesOfClass(type, new AABB(center, center).inflate(r));
    }

    // ---------------------------------------------------------------- HOS-C01

    @GameTest(template = T)
    public static void hostile_infestation_spawner_ignores_close_player(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos rel = new BlockPos(3, 2, 3);
        clear(h, 2, 2, 2, 4, 3, 4);
        h.setBlock(rel.below(), Blocks.STONE);
        BlockPos pos = h.absolutePos(rel);
        ServerPlayer player = HostileTestUtil.survival(h, Vec3.atBottomCenterOf(rel).add(1.0, 0.0, 0.0));
        try {
            withDifficulty(level.getServer(), Difficulty.HARD, () -> {
                check(sw(ParityConfig.NATIVE_INFESTATION_SPAWNER_RULE, true,
                    () -> Silverfish.checkSilverfishSpawnRules(EntityType.SILVERFISH, level, MobSpawnType.SPAWNER, pos, level.random)),
                    "a silverfish spawner failed next to a player (native: spawners skip the 5-block check)");
                check(sw(ParityConfig.NATIVE_INFESTATION_SPAWNER_RULE, true,
                    () -> Endermite.checkEndermiteSpawnRules(EntityType.ENDERMITE, level, MobSpawnType.SPAWNER, pos, level.random)),
                    "an endermite spawner failed next to a player");
                check(!sw(ParityConfig.NATIVE_INFESTATION_SPAWNER_RULE, true,
                    () -> Silverfish.checkSilverfishSpawnRules(EntityType.SILVERFISH, level, MobSpawnType.NATURAL, pos, level.random)),
                    "natural silverfish spawns must still keep 5 blocks from players");
                check(!sw(ParityConfig.NATIVE_INFESTATION_SPAWNER_RULE, false,
                    () -> Silverfish.checkSilverfishSpawnRules(EntityType.SILVERFISH, level, MobSpawnType.SPAWNER, pos, level.random)),
                    "switch off: the 1.21.1 spawner check should fail next to a player");
                return null;
            });
        } finally {
            HostileTestUtil.remove(player);
        }
        h.succeed();
    }

    // ---------------------------------------------------------------- HOS-S05, C07, C11

    private static Ghast ghastAt(GameTestHelper h, BlockPos rel) {
        Ghast ghast = EntityType.GHAST.create(h.getLevel());
        Vec3 pos = h.absoluteVec(Vec3.atLowerCornerOf(rel));
        ghast.moveTo(pos.x, pos.y, pos.z + 0.5, 0.0F, 0.0F);
        return ghast;
    }

    @GameTest(template = BIG)
    public static void hostile_ghast_flying_speed(GameTestHelper h) {
        clear(h, 4, 6, 8, 14, 13, 16);
        BlockPos rel = new BlockPos(8, 8, 12);
        double on = sw(ParityConfig.NATIVE_GHAST_MOVEMENT, true, () -> {
            Ghast g = ghastAt(h, rel);
            check(g.getAttribute(Attributes.FLYING_SPEED) != null && Math.abs(g.getAttributeBaseValue(Attributes.FLYING_SPEED) - 0.06) < 1e-9,
                "the ghast has no flying_speed 0.06");
            g.getAttribute(Attributes.FLYING_SPEED).setBaseValue(0.3);
            g.getMoveControl().setWantedPosition(g.getX() + 2.0, g.getY(), g.getZ(), 1.0);
            g.getMoveControl().tick();
            return g.getDeltaMovement().x;
        });
        check(Math.abs(on - 0.5) < 1e-6, "flying_speed 0.3 should give an impulse of 0.5, got " + on);
        double off = sw(ParityConfig.NATIVE_GHAST_MOVEMENT, false, () -> {
            Ghast g = ghastAt(h, rel);
            g.getAttribute(Attributes.FLYING_SPEED).setBaseValue(0.3);
            g.getMoveControl().setWantedPosition(g.getX() + 2.0, g.getY(), g.getZ(), 1.0);
            g.getMoveControl().tick();
            return g.getDeltaMovement().x;
        });
        check(Math.abs(off - 0.1) < 1e-9, "switch off: the 1.21.1 impulse is 0.1, got " + off);
        h.succeed();
    }

    @GameTest(template = BIG)
    public static void hostile_ghast_reach_test_sweeps_destination(GameTestHelper h) {
        clear(h, 4, 6, 8, 14, 13, 16);
        BlockPos rel = new BlockPos(8, 8, 12);
        // the block only overlaps the box at the destination (+2.5), not at the 1.21.1 whole-block steps (+1, +2)
        h.setBlock(rel.offset(4, 1, 0), Blocks.STONE);
        boolean onReached = sw(ParityConfig.NATIVE_GHAST_MOVEMENT, true, () -> {
            Ghast g = ghastAt(h, rel);
            g.getMoveControl().setWantedPosition(g.getX() + 2.5, g.getY(), g.getZ(), 1.0);
            g.getMoveControl().tick();
            return g.getMoveControl().hasWanted();
        });
        check(!onReached, "the ghast accepted a move whose destination box hits a block (native sweeps the destination)");
        boolean offReached = sw(ParityConfig.NATIVE_GHAST_MOVEMENT, false, () -> {
            Ghast g = ghastAt(h, rel);
            g.getMoveControl().setWantedPosition(g.getX() + 2.5, g.getY(), g.getZ(), 1.0);
            g.getMoveControl().tick();
            return g.getMoveControl().hasWanted();
        });
        check(offReached, "switch off: the 1.21.1 test never samples the destination and should accept");
        h.succeed();
    }

    @GameTest(template = T)
    public static void hostile_flying_mob_no_ground_friction(GameTestHelper h) {
        clear(h, 1, 2, 1, 5, 4, 5);
        h.setBlock(new BlockPos(3, 1, 3), Blocks.STONE);
        double on = sw(ParityConfig.NATIVE_FLYING_TRAVEL, true, () -> phantomGroundSlide(h));
        check(Math.abs(on - 0.1 * 0.91F) < 1e-6, "a grounded phantom should keep 0.91 drag, got " + on);
        double off = sw(ParityConfig.NATIVE_FLYING_TRAVEL, false, () -> phantomGroundSlide(h));
        check(Math.abs(off - 0.1 * (0.6F * 0.91F)) < 1e-6, "switch off: 1.21.1 uses stone friction 0.546, got " + off);
        h.succeed();
    }

    private static double phantomGroundSlide(GameTestHelper h) {
        Phantom phantom = EntityType.PHANTOM.create(h.getLevel());
        Vec3 pos = h.absoluteVec(new Vec3(3.5, 2.0, 3.5));
        phantom.moveTo(pos.x, pos.y, pos.z, 0.0F, 0.0F);
        phantom.setOnGround(true);
        phantom.setDeltaMovement(0.1, 0.0, 0.0);
        phantom.travel(Vec3.ZERO);
        return phantom.getDeltaMovement().x;
    }

    // ---------------------------------------------------------------- HOS-C05

    private static double averageThrowSpeed(GameTestHelper h) {
        Witch witch = h.spawnWithNoFreeWill(EntityType.WITCH, new Vec3(2.5, 2.0, 3.5));
        Zombie target = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new Vec3(4.0, 2.0, 3.5));
        double total = 0.0;
        for (int i = 0; i < 6; i++) {
            witch.performRangedAttack(target, 1.0F);
            List<ThrownPotion> potions = around(h, ThrownPotion.class, witch.position(), 4.0);
            check(potions.size() == 1, "expected one thrown potion, found " + potions.size());
            total += potions.get(0).getDeltaMovement().length();
            potions.get(0).discard();
        }
        witch.discard();
        target.discard();
        return total / 6.0;
    }

    @GameTest(template = T)
    public static void hostile_witch_close_throw_is_slow(GameTestHelper h) {
        clear(h, 1, 2, 1, 5, 4, 5);
        double on = sw(ParityConfig.NATIVE_WITCH_THROW, true, () -> averageThrowSpeed(h));
        check(on < 0.6, "a point-blank witch throw should be about 0.45, average " + on);
        double off = sw(ParityConfig.NATIVE_WITCH_THROW, false, () -> averageThrowSpeed(h));
        check(off > 0.6, "switch off: 1.21.1 throws at 0.75, average " + off);
        h.succeed();
    }

    // ---------------------------------------------------------------- HOS-C08

    private static boolean caveSpiderKeepsClimbTarget(GameTestHelper h) {
        CaveSpider spider = EntityType.CAVE_SPIDER.create(h.getLevel());
        BlockPos target = h.absolutePos(new BlockPos(3, 2, 3));
        spider.moveTo(target.getX() + 0.5 + 0.6, target.getY(), target.getZ() + 0.5, 0.0F, 0.0F);
        PathNavigation navigation = spider.getNavigation();
        set(navigation, "pathToPosition", target);
        navigation.tick();
        return get(navigation, "pathToPosition") != null;
    }

    @GameTest(template = T)
    public static void hostile_cave_spider_arrival_radius(GameTestHelper h) {
        check(sw(ParityConfig.NATIVE_CLIMBER_ARRIVAL, true, () -> caveSpiderKeepsClimbTarget(h)),
            "a cave spider 0.78 from its climb target counted as arrived (native radius is its width, 0.7)");
        check(!sw(ParityConfig.NATIVE_CLIMBER_ARRIVAL, false, () -> caveSpiderKeepsClimbTarget(h)),
            "switch off: NeoForge's 1.0 radius should count it as arrived");
        h.succeed();
    }

    // ---------------------------------------------------------------- HOS-C09, C15, C16, C18

    @GameTest(template = T)
    public static void hostile_slime_spawner_fails_on_peaceful(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos pos = h.absolutePos(new BlockPos(3, 2, 3));
        withDifficulty(level.getServer(), Difficulty.PEACEFUL, () -> {
            check(!sw(ParityConfig.NATIVE_SPAWN_DETAILS, true,
                () -> Slime.checkSlimeSpawnRules(EntityType.SLIME, level, MobSpawnType.SPAWNER, pos, level.random)),
                "a slime spawner succeeded on Peaceful");
            check(sw(ParityConfig.NATIVE_SPAWN_DETAILS, false,
                () -> Slime.checkSlimeSpawnRules(EntityType.SLIME, level, MobSpawnType.SPAWNER, pos, level.random)),
                "switch off: the 1.21.1 spawner path skips the Peaceful check");
            return null;
        });
        h.succeed();
    }

    private static long surfaceSlimeFloats(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        Holder<net.minecraft.world.level.biome.Biome> swamp = level.registryAccess().registryOrThrow(Registries.BIOME).getHolderOrThrow(Biomes.SWAMP);
        LevelAccessor swampLevel = proxy(LevelAccessor.class, level,
            overrides("getBiome", swamp, "getMoonBrightness", 1.0F, "getDifficulty", Difficulty.HARD));
        BlockPos at = h.absolutePos(new BlockPos(3, 2, 3));
        BlockPos pos = new BlockPos(at.getX(), 60, at.getZ());
        HostileTestUtil.RecordingRandom random = new HostileTestUtil.RecordingRandom(7L, 0.0F);
        Slime.checkSlimeSpawnRules(EntityType.SLIME, swampLevel, MobSpawnType.NATURAL, pos, random);
        return random.count("float");
    }

    @GameTest(template = T)
    public static void hostile_surface_slime_one_draw(GameTestHelper h) {
        long on = sw(ParityConfig.NATIVE_SPAWN_DETAILS, true, () -> surfaceSlimeFloats(h));
        check(on == 1, "native surface slime spawn draws one float, drew " + on);
        long off = sw(ParityConfig.NATIVE_SPAWN_DETAILS, false, () -> surfaceSlimeFloats(h));
        check(off == 2, "switch off: 1.21.1 draws two floats, drew " + off);
        h.succeed();
    }

    private static String firstSlimeSpawnDraw(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        HostileTestUtil.RecordingRandom random = new HostileTestUtil.RecordingRandom(3L, -1.0F);
        ServerLevelAccessor recording = proxy(ServerLevelAccessor.class, level, overrides("getRandom", random));
        Slime slime = EntityType.SLIME.create(level);
        slime.finalizeSpawn(recording, level.getCurrentDifficultyAt(h.absolutePos(BlockPos.ZERO)), MobSpawnType.NATURAL, null);
        return random.calls.isEmpty() ? "" : random.calls.get(0);
    }

    @GameTest(template = T)
    public static void hostile_slime_size_after_mob_draws(GameTestHelper h) {
        String on = sw(ParityConfig.NATIVE_SPAWN_DETAILS, true, () -> firstSlimeSpawnDraw(h));
        check(!on.equals("int:3"), "native rolls the slime size after Mob.finalizeSpawn's draws; the first draw was the size");
        String off = sw(ParityConfig.NATIVE_SPAWN_DETAILS, false, () -> firstSlimeSpawnDraw(h));
        check(off.equals("int:3"), "switch off: 1.21.1 rolls the size first, first draw was " + off);
        h.succeed();
    }

    private static float oSquishAfterTick(GameTestHelper h) {
        Slime slime = h.spawnWithNoFreeWill(EntityType.SLIME, new Vec3(3.5, 2.0, 3.5));
        slime.squish = 0.0F;
        slime.targetSquish = 1.0F;
        slime.tick();
        float o = slime.oSquish;
        slime.discard();
        return o;
    }

    @GameTest(template = T)
    public static void hostile_slime_squish_interpolates(GameTestHelper h) {
        float on = sw(ParityConfig.NATIVE_SLIME_SQUISH, true, () -> oSquishAfterTick(h));
        check(on == 0.0F, "oSquish should hold last tick's squish (0), got " + on);
        float off = sw(ParityConfig.NATIVE_SLIME_SQUISH, false, () -> oSquishAfterTick(h));
        check(off == 0.5F, "switch off: 1.21.1 copies the new squish (0.5), got " + off);
        h.succeed();
    }

    // ---------------------------------------------------------------- HOS-C10

    private static boolean swellsAtDyingTarget(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        Creeper creeper = EntityType.CREEPER.create(level);
        Zombie target = EntityType.ZOMBIE.create(level);
        Vec3 pos = h.absoluteVec(new Vec3(2.5, 2.0, 3.5));
        creeper.moveTo(pos.x, pos.y, pos.z, 0.0F, 0.0F);
        target.moveTo(pos.x + 2.0, pos.y, pos.z, 0.0F, 0.0F);
        target.setHealth(0.0F);
        creeper.setTarget(target);
        SwellGoal goal = new SwellGoal(creeper);
        return goal.canUse();
    }

    @GameTest(template = T)
    public static void hostile_creeper_ignores_dying_target(GameTestHelper h) {
        clear(h, 1, 2, 1, 5, 4, 5);
        check(!sw(ParityConfig.NATIVE_SWELL_GOAL, true, () -> swellsAtDyingTarget(h)), "the creeper started swelling at a dying target");
        check(sw(ParityConfig.NATIVE_SWELL_GOAL, false, () -> swellsAtDyingTarget(h)), "switch off: 1.21.1 swells at a dying target");
        h.succeed();
    }

    // ---------------------------------------------------------------- HOS-C12

    private static Mobs vexReload(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        Evoker evoker = h.spawnWithNoFreeWill(EntityType.EVOKER, new Vec3(2.5, 2.0, 3.5));
        Vex vex = EntityType.VEX.create(level);
        vex.moveTo(h.absoluteVec(new Vec3(3.5, 3.0, 3.5)));
        vex.setOwner(evoker);
        CompoundTag tag = vex.saveWithoutId(new CompoundTag());
        Vex reloaded = EntityType.VEX.create(level);
        reloaded.load(tag);
        Mobs result = new Mobs(evoker, reloaded.getOwner(), tag.hasUUID("owner"));
        evoker.discard();
        return result;
    }

    private record Mobs(LivingEntity evoker, LivingEntity owner, boolean saved) {
    }

    @GameTest(template = T)
    public static void hostile_vex_owner_survives_reload(GameTestHelper h) {
        Mobs on = sw(ParityConfig.NATIVE_VEX_OWNER, true, () -> vexReload(h));
        check(on.saved() && on.owner() == on.evoker(), "a reloaded vex lost its evoker owner");
        Mobs off = sw(ParityConfig.NATIVE_VEX_OWNER, false, () -> vexReload(h));
        check(!off.saved() && off.owner() == null, "switch off: 1.21.1 does not save the owner");
        h.succeed();
    }

    // ---------------------------------------------------------------- HOS-C13

    private static Creeper chargedCreeper(GameTestHelper h) {
        Creeper creeper = EntityType.CREEPER.create(h.getLevel());
        creeper.moveTo(h.absoluteVec(new Vec3(1.5, 2.0, 1.5)));
        CompoundTag tag = new CompoundTag();
        creeper.addAdditionalSaveData(tag);
        tag.putBoolean("powered", true);
        creeper.readAdditionalSaveData(tag);
        return creeper;
    }

    private static int killAndCountHeads(GameTestHelper h, Creeper creeper) {
        Zombie zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new Vec3(3.5, 2.0, 3.5));
        zombie.hurt(h.getLevel().damageSources().mobAttack(creeper), 1000.0F);
        int heads = 0;
        for (ItemEntity item : around(h, ItemEntity.class, zombie.position(), 3.0)) {
            if (item.getItem().is(Items.ZOMBIE_HEAD)) {
                heads += item.getItem().getCount();
            }
            item.discard();
        }
        return heads;
    }

    @GameTest(template = T)
    public static void hostile_charged_creeper_heads_from_loot_table(GameTestHelper h) {
        clear(h, 1, 2, 1, 5, 4, 5);
        sw(ParityConfig.NATIVE_CHARGED_CREEPER_LOOT, true, () -> {
            Creeper creeper = chargedCreeper(h);
            check(!creeper.canDropMobsSkull(), "the victims' hard-coded head drop is still on");
            int first = killAndCountHeads(h, creeper);
            check(first == 1, "the charged_creeper loot table dropped " + first + " zombie heads, expected 1");
            int second = killAndCountHeads(h, creeper);
            check(second == 0, "a charged creeper dropped a second head");
        });
        sw(ParityConfig.NATIVE_CHARGED_CREEPER_LOOT, false, () -> {
            Creeper creeper = chargedCreeper(h);
            check(creeper.canDropMobsSkull(), "switch off: the 1.21.1 hard-coded drop should be used");
            check(killAndCountHeads(h, creeper) == 1, "switch off: the 1.21.1 drop gives one head");
        });
        h.succeed();
    }

    // ---------------------------------------------------------------- HOS-C14, S06

    private static boolean endermanSeesStare(GameTestHelper h) {
        EnderMan enderman = EntityType.ENDERMAN.create(h.getLevel());
        Vec3 pos = h.absoluteVec(new Vec3(1.5, 2.0, 3.5));
        enderman.moveTo(pos.x, pos.y, pos.z, 0.0F, 0.0F);
        Player player = h.makeMockPlayer(GameType.SURVIVAL);
        player.moveTo(pos.x + 4.0, pos.y, pos.z, 0.0F, 0.0F);
        player.lookAt(EntityAnchorArgument.Anchor.EYES, enderman.getEyePosition());
        player.getInventory().armor.set(3, new ItemStack(Items.DRAGON_HEAD));
        return call(EnderMan.class, enderman, "isLookingAtMe", types(Player.class), player);
    }

    @GameTest(template = T)
    public static void hostile_gaze_disguise_reads_tag(GameTestHelper h) {
        clear(h, 1, 2, 1, 5, 4, 5);
        check(endermanSeesStare(h), "test setup: the enderman should see a player with a dragon head");
        HostileTestUtil.withTag(Items.DRAGON_HEAD.builtInRegistryHolder(), HostileTags.GAZE_DISGUISE_EQUIPMENT, () -> {
            check(!sw(ParityConfig.NATIVE_DATAPACK_TAGS, true, () -> endermanSeesStare(h)),
                "an item added to #gaze_disguise_equipment did not disguise the player");
            check(sw(ParityConfig.NATIVE_DATAPACK_TAGS, false, () -> endermanSeesStare(h)),
                "switch off: 1.21.1 only knows the carved pumpkin");
        });
        check(Items.CARVED_PUMPKIN.builtInRegistryHolder().is(HostileTags.GAZE_DISGUISE_EQUIPMENT), "the tag does not hold the carved pumpkin");
        h.succeed();
    }


    // ---------------------------------------------------------------- HOS-I02, I03, I11

    private static boolean pillagerGoesForFarBanner(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        Pillager pillager = EntityType.PILLAGER.create(level);
        Vec3 start = h.absoluteVec(new Vec3(2.5, 1.0, 12.5));
        pillager.moveTo(start.x, start.y, start.z, 0.0F, 0.0F);
        pillager.setOnGround(true);
        pillager.setCurrentRaid(new Raid(9001, level, BlockPos.containing(start)));
        ItemStack banner = Raid.getLeaderBannerInstance(level.registryAccess().lookupOrThrow(Registries.BANNER_PATTERN));
        ItemEntity item = new ItemEntity(level, start.x + 20.0, start.y, start.z, banner);
        item.setDeltaMovement(Vec3.ZERO);
        item.setNoPickUpDelay();
        level.addFreshEntity(item);
        try {
            Raider.ObtainRaidLeaderBannerGoal<Pillager> goal = pillager.new ObtainRaidLeaderBannerGoal<>(pillager);
            return goal.canUse();
        } finally {
            item.discard();
        }
    }

    @GameTest(template = BIG)
    public static void hostile_raider_banner_follow_range(GameTestHelper h) {
        clear(h, 1, 1, 10, 23, 3, 14);
        for (int x = 1; x <= 23; x++) {
            for (int z = 10; z <= 14; z++) {
                h.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
            }
        }
        check(sw(ParityConfig.NATIVE_RAIDER_BANNER_GOAL, true, () -> pillagerGoesForFarBanner(h)),
            "a pillager did not go for a reachable banner 20 blocks away (native: within its follow range 32)");
        check(!sw(ParityConfig.NATIVE_RAIDER_BANNER_GOAL, false, () -> pillagerGoesForFarBanner(h)),
            "switch off: 1.21.1 looks only 16 blocks out");
        h.succeed();
    }

    private static boolean leaderStaysAfterLeaving(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos center = h.absolutePos(new BlockPos(3, 2, 3));
        Raid raid = new Raid(9002, level, center);
        Pillager pillager = EntityType.PILLAGER.create(level);
        pillager.moveTo(Vec3.atBottomCenterOf(center));
        pillager.setCurrentRaid(raid);
        pillager.setWave(1);
        raid.addWaveMob(1, pillager, false);
        raid.setLeader(1, pillager);
        pillager.setPatrolLeader(true);
        pillager.moveTo(Vec3.atBottomCenterOf(center).add(200.0, 0.0, 0.0));
        call(Raid.class, raid, "updateRaiders", types());
        return raid.getLeader(1) == pillager;
    }

    @GameTest(template = T)
    public static void hostile_raid_leader_cleared_when_leaving(GameTestHelper h) {
        check(!sw(ParityConfig.NATIVE_RAID_LEADER_CLEANUP, true, () -> leaderStaysAfterLeaving(h)),
            "a captain who left the raid is still the wave's leader");
        check(sw(ParityConfig.NATIVE_RAID_LEADER_CLEANUP, false, () -> leaderStaysAfterLeaving(h)),
            "switch off: 1.21.1 keeps the leader");
        h.succeed();
    }

    @GameTest(template = T)
    public static void hostile_ominous_banner_uncommon(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        var patterns = level.registryAccess().lookupOrThrow(Registries.BANNER_PATTERN);
        ItemStack legacy = sw(ParityConfig.NATIVE_OMINOUS_BANNER, false, () -> Raid.getLeaderBannerInstance(patterns));
        check(legacy.getRarity() == Rarity.COMMON && legacy.getHoverName().getStyle().getColor() != null,
            "switch off: the 1.21.1 banner has a gold name and common rarity");
        sw(ParityConfig.NATIVE_OMINOUS_BANNER, true, () -> {
            ItemStack banner = Raid.getLeaderBannerInstance(patterns);
            check(banner.getRarity() == Rarity.UNCOMMON, "the ominous banner is not Uncommon");
            check(banner.get(DataComponents.ITEM_NAME).equals(OminousBanners.nativeName()), "the ominous banner name still has a style");
            ItemStack loaded = ItemStack.parseOptional(level.registryAccess(), (CompoundTag) legacy.save(level.registryAccess()));
            check(loaded.getRarity() == Rarity.UNCOMMON && ItemStack.matches(loaded, banner), "an old gold-named banner was not updated on load");
        });
        h.succeed();
    }

    // ---------------------------------------------------------------- HOS-I04, I05, I06, I12

    private static float shulkerEyeHeightOpen(GameTestHelper h) {
        Shulker shulker = EntityType.SHULKER.create(h.getLevel());
        shulker.moveTo(h.absoluteVec(new Vec3(3.5, 2.0, 3.5)));
        set(shulker, "currentPeekAmountO", 0.0F);
        set(shulker, "currentPeekAmount", 1.0F);
        call(Shulker.class, shulker, "onPeekAmountChange", types());
        return shulker.getEyeHeight();
    }

    @GameTest(template = T)
    public static void hostile_shulker_eye_height_grows_open(GameTestHelper h) {
        clear(h, 2, 2, 2, 4, 4, 4);
        float on = sw(ParityConfig.NATIVE_SHULKER_PEEK_DIMENSIONS, true, () -> shulkerEyeHeightOpen(h));
        check(Math.abs(on - 1.0F) < 1e-5, "an open floor shulker's eye height should be 1.0, got " + on);
        float off = sw(ParityConfig.NATIVE_SHULKER_PEEK_DIMENSIONS, false, () -> shulkerEyeHeightOpen(h));
        check(Math.abs(off - 0.5F) < 1e-5, "switch off: 1.21.1 keeps 0.5, got " + off);
        h.succeed();
    }

    private static boolean scaledShulkerCanStay(GameTestHelper h, BlockPos target) {
        Shulker shulker = EntityType.SHULKER.create(h.getLevel());
        shulker.getAttribute(Attributes.SCALE).setBaseValue(3.0);
        shulker.moveTo(h.absoluteVec(new Vec3(1.5, 2.0, 1.5)));
        return call(Shulker.class, shulker, "canStayAt", types(BlockPos.class, Direction.class), target, Direction.DOWN);
    }

    @GameTest(template = BIG)
    public static void hostile_scaled_shulker_centred_box(GameTestHelper h) {
        clear(h, 4, 1, 4, 16, 10, 16);
        BlockPos rel = new BlockPos(10, 2, 10);
        h.setBlock(rel.below(), Blocks.STONE);
        // inside the 1.21.1 box (shifted +1 x/z) only; the native box ends exactly at its face
        h.setBlock(rel.offset(2, 1, 0), Blocks.STONE);
        BlockPos target = h.absolutePos(rel);
        check(sw(ParityConfig.NATIVE_SHULKER_SCALED_BOUNDS, true, () -> scaledShulkerCanStay(h, target)),
            "a scale-3 shulker refused a spot that its centred box fits");
        check(!sw(ParityConfig.NATIVE_SHULKER_SCALED_BOUNDS, false, () -> scaledShulkerCanStay(h, target)),
            "switch off: the 1.21.1 off-centre box hits the block");
        h.succeed();
    }

    private static double shulkerSlide(GameTestHelper h) {
        Shulker shulker = EntityType.SHULKER.create(h.getLevel());
        shulker.getAttribute(Attributes.SCALE).setBaseValue(2.0);
        BlockPos pos = h.absolutePos(new BlockPos(3, 2, 3));
        shulker.moveTo(Vec3.atBottomCenterOf(pos));
        set(shulker, "clientOldAttachPosition", pos.east());
        set(shulker, "clientSideTeleportInterpolation", 6);
        Optional<Vec3> offset = shulker.getRenderPosition(0.0F);
        return offset.map(v -> v.x).orElse(0.0);
    }

    @GameTest(template = T)
    public static void hostile_shulker_teleport_slide_scaled(GameTestHelper h) {
        double on = sw(ParityConfig.NATIVE_SHULKER_SCALED_BOUNDS, true, () -> shulkerSlide(h));
        check(Math.abs(on - 2.0) < 1e-9, "the slide should be multiplied by scale 2, got " + on);
        double off = sw(ParityConfig.NATIVE_SHULKER_SCALED_BOUNDS, false, () -> shulkerSlide(h));
        check(Math.abs(off - 1.0) < 1e-9, "switch off: 1.21.1 ignores the scale, got " + off);
        h.succeed();
    }

    private static ShulkerBullet bulletAfterTick(GameTestHelper h) {
        ServerLevel overworld = h.getLevel();
        ServerLevel nether = overworld.getServer().getLevel(net.minecraft.world.level.Level.NETHER);
        Zombie netherTarget = EntityType.ZOMBIE.create(nether);
        netherTarget.moveTo(new Vec3(0.5, 64.0, 0.5));
        Shulker shooter = EntityType.SHULKER.create(overworld);
        shooter.moveTo(h.absoluteVec(new Vec3(1.5, 2.0, 1.5)));
        ShulkerBullet bullet = new ShulkerBullet(overworld, shooter, netherTarget, Direction.Axis.Y);
        bullet.moveTo(h.absoluteVec(new Vec3(3.5, 3.0, 3.5)));
        bullet.setDeltaMovement(Vec3.ZERO);
        set(bullet, "targetDeltaX", 0.0);
        set(bullet, "targetDeltaY", 0.0);
        set(bullet, "targetDeltaZ", 0.0);
        bullet.tick();
        return bullet;
    }

    @GameTest(template = T)
    public static void hostile_shulker_bullet_drops_other_dimension_target(GameTestHelper h) {
        clear(h, 1, 2, 1, 5, 4, 5);
        ShulkerBullet on = sw(ParityConfig.NATIVE_SHULKER_BULLET_TICK, true, () -> bulletAfterTick(h));
        check(get(on, "finalTarget") == null && on.getDeltaMovement().y < 0.0, "the bullet kept homing on a target in another dimension");
        ShulkerBullet off = sw(ParityConfig.NATIVE_SHULKER_BULLET_TICK, false, () -> bulletAfterTick(h));
        check(get(off, "finalTarget") != null && off.getDeltaMovement().y == 0.0, "switch off: 1.21.1 keeps the target and homes");
        h.succeed();
    }

    // ---------------------------------------------------------------- HOS-I07

    @GameTest(template = T)
    public static void hostile_ravager_roar_native_targets(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        clear(h, 1, 2, 1, 5, 4, 5);
        Ravager ravager = h.spawnWithNoFreeWill(EntityType.RAVAGER, new Vec3(3.5, 2.0, 3.5));
        ArmorStand stand = h.spawn(EntityType.ARMOR_STAND, new Vec3(1.5, 2.0, 3.5));
        ServerPlayer player = HostileTestUtil.survival(h, new Vec3(5.0, 2.0, 3.5));
        try {
            withRule(level.getServer(), GameRules.RULE_MOBGRIEFING, false, () -> {
                sw(ParityConfig.NATIVE_RAVAGER_ROAR, true, () -> {
                    stand.setDeltaMovement(Vec3.ZERO);
                    player.setDeltaMovement(Vec3.ZERO);
                    call(Ravager.class, ravager, "roar", types());
                    check(stand.getDeltaMovement().lengthSqr() == 0.0, "the roar pushed an armour stand with mob griefing off");
                    check(player.getDeltaMovement().horizontalDistance() < 1.0, "the roar pushed a player on the server (only the 0.4 hit knockback is native)");
                });
                sw(ParityConfig.NATIVE_RAVAGER_ROAR, false, () -> {
                    stand.setDeltaMovement(Vec3.ZERO);
                    player.setDeltaMovement(Vec3.ZERO);
                    call(Ravager.class, ravager, "roar", types());
                    check(stand.getDeltaMovement().lengthSqr() > 0.0 && player.getDeltaMovement().horizontalDistance() > 1.0,
                        "switch off: the 1.21.1 roar pushes both");
                });
                return null;
            });
        } finally {
            HostileTestUtil.remove(player);
        }
        h.succeed();
    }

    // ---------------------------------------------------------------- HOS-I10, C17

    private static List<String> patrolDraws(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        long time = level.getDayTime();
        HostileTestUtil.RecordingRandom random = new HostileTestUtil.RecordingRandom(5L, -1.0F);
        try {
            level.setDayTime(1000L);
            level.updateSkyBrightness();
            return withRule(level.getServer(), GameRules.RULE_DO_PATROL_SPAWNING, true,
                () -> HostileTestUtil.withLevelRandom(level, random, () -> {
                    new PatrolSpawner().tick(level, true, true);
                    return random.calls;
                }));
        } finally {
            level.setDayTime(time);
            level.updateSkyBrightness();
        }
    }

    @GameTest(template = T)
    public static void hostile_patrol_spawner_draws_in_first_days(GameTestHelper h) {
        List<String> on = sw(ParityConfig.NATIVE_PATROL_SPAWNER, true, () -> patrolDraws(h));
        check(on.size() >= 2 && on.get(1).equals("int:5"), "native rolls 1-in-5 during days 0-4 too, draws " + on);
        List<String> off = sw(ParityConfig.NATIVE_PATROL_SPAWNER, false, () -> patrolDraws(h));
        check(off.size() == 1, "switch off: 1.21.1 returns before any draw but the timer, draws " + off);
        h.succeed();
    }

    private static List<String> phantomDraws(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        long time = level.getDayTime();
        HostileTestUtil.RecordingRandom random = new HostileTestUtil.RecordingRandom(5L, 0.0F);
        ServerPlayer player = HostileTestUtil.survival(h, new Vec3(3.5, 2.0, 3.5));
        try {
            level.setDayTime(18000L);
            level.updateSkyBrightness();
            return withDifficulty(level.getServer(), Difficulty.HARD, () -> withRule(level.getServer(), GameRules.RULE_DOINSOMNIA, true,
                () -> HostileTestUtil.withLevelRandom(level, random, () -> {
                    new PhantomSpawner().tick(level, true, true);
                    return random.calls;
                })));
        } finally {
            HostileTestUtil.remove(player);
            level.setDayTime(time);
            level.updateSkyBrightness();
        }
    }

    @GameTest(template = T)
    public static void hostile_phantom_group_size_rolled_late(GameTestHelper h) {
        List<String> on = sw(ParityConfig.NATIVE_PHANTOM_SPAWNER_RNG, true, () -> phantomDraws(h));
        check(!on.contains("int:4"), "the group size was rolled before the insomnia check, draws " + on);
        List<String> off = sw(ParityConfig.NATIVE_PHANTOM_SPAWNER_RNG, false, () -> phantomDraws(h));
        check(off.size() >= 2 && off.get(1).equals("int:4"), "switch off: NeoForge rolls the size first, draws " + off);
        h.succeed();
    }

    // ---------------------------------------------------------------- HOS-P05, P06, P07, P08

    private static int breezeShotsAtCloseTarget(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        Breeze breeze = h.spawnWithNoFreeWill(EntityType.BREEZE, new Vec3(3.5, 2.0, 3.5));
        Zombie target = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new Vec3(4.1, 2.0, 3.5));
        breeze.getBrain().setMemory(MemoryModuleType.ATTACK_TARGET, target);
        call(Shoot.class, new Shoot(), "tick", types(ServerLevel.class, Breeze.class, long.class), level, breeze, level.getGameTime());
        List<BreezeWindCharge> charges = around(h, BreezeWindCharge.class, breeze.position(), 4.0);
        int count = charges.size();
        charges.forEach(Entity::discard);
        breeze.discard();
        target.discard();
        return count;
    }

    @GameTest(template = T)
    public static void hostile_breeze_fires_without_facing_check(GameTestHelper h) {
        clear(h, 1, 2, 1, 5, 4, 5);
        check(sw(ParityConfig.NATIVE_BREEZE_SHOOT, true, () -> breezeShotsAtCloseTarget(h)) == 1, "the breeze wasted its shot at a close target");
        check(sw(ParityConfig.NATIVE_BREEZE_SHOOT, false, () -> breezeShotsAtCloseTarget(h)) == 0,
            "switch off: 1.21.1 skips the shot when the target is not within 60 degrees");
        Breeze breeze = EntityType.BREEZE.create(h.getLevel());
        Zombie near = EntityType.ZOMBIE.create(h.getLevel());
        breeze.moveTo(h.absoluteVec(new Vec3(3.5, 2.0, 3.5)));
        near.moveTo(h.absoluteVec(new Vec3(4.5, 2.0, 3.5)));
        check(sw(ParityConfig.NATIVE_BREEZE_SHOOT, true,
                () -> (boolean) call(Shoot.class, null, "isTargetWithinRange", types(Breeze.class, LivingEntity.class), breeze, near)),
            "native breezes shoot at targets within 2 blocks");
        check(!sw(ParityConfig.NATIVE_BREEZE_SHOOT, false,
                () -> (boolean) call(Shoot.class, null, "isTargetWithinRange", types(Breeze.class, LivingEntity.class), breeze, near)),
            "switch off: 1.21.1 needs more than 2 blocks");
        h.succeed();
    }

    @GameTest(template = T)
    public static void hostile_breeze_wind_charge_height(GameTestHelper h) {
        Breeze breeze = EntityType.BREEZE.create(h.getLevel());
        breeze.moveTo(h.absoluteVec(new Vec3(3.5, 2.0, 3.5)));
        double on = sw(ParityConfig.NATIVE_BREEZE_SHOOT, true, () -> new BreezeWindCharge(breeze, h.getLevel()).getY() - breeze.getY());
        double expected = breeze.getBbHeight() / 2.0F + 0.3F;
        check(Math.abs(on - expected) < 1e-6, "the wind charge should start at height/2 + 0.3 = " + expected + ", got " + on);
        double off = sw(ParityConfig.NATIVE_BREEZE_SHOOT, false, () -> new BreezeWindCharge(breeze, h.getLevel()).getY() - breeze.getY());
        check(Math.abs(off - (breeze.getEyeHeight() - 0.4)) < 1e-6, "switch off: 1.21.1 starts at eye - 0.4, got " + off);
        h.succeed();
    }

    /** Drives one breeze's stop-attacking predicate: attackable once, then out of range; returns the checks until it stops. */
    private static int checksUntilStop(GameTestHelper h) {
        Breeze breeze = EntityType.BREEZE.create(h.getLevel());
        breeze.moveTo(h.absoluteVec(new Vec3(1.5, 2.0, 3.5)));
        Player target = h.makeMockPlayer(GameType.SURVIVAL);
        target.moveTo(h.absoluteVec(new Vec3(4.5, 2.0, 3.5)));
        breeze.getBrain().setMemory(MemoryModuleType.ATTACK_TARGET, target);
        java.util.function.Predicate<LivingEntity> original = t -> !net.minecraft.world.entity.ai.sensing.Sensor.isEntityAttackable(breeze, t);
        java.util.function.Predicate<LivingEntity> stop = BreezeTargetMemory.of(breeze);
        check(stop != null, "the breeze brain was not built with the native stop-attacking test");
        check(!original.test(target), "test setup: the breeze cannot attack the player");
        check(!stop.test(target), "an attackable target was dropped");
        target.moveTo(target.position().add(0.0, 40.0, 0.0));
        for (int i = 1; i <= 200; i++) {
            if (stop.test(target)) {
                return i;
            }
        }
        return -1;
    }

    @GameTest(template = T)
    public static void hostile_breeze_remembers_lost_target(GameTestHelper h) {
        clear(h, 1, 2, 1, 5, 4, 5);
        int on = sw(ParityConfig.NATIVE_BREEZE_TARGET_MEMORY, true, () -> checksUntilStop(h));
        check(on == 101, "native drops a lost target after 100 more checks, here after " + on);
        int off = sw(ParityConfig.NATIVE_BREEZE_TARGET_MEMORY, false, () -> checksUntilStop(h));
        check(off == 1, "switch off: 1.21.1 drops it at the first failed check, here after " + off);
        h.succeed();
    }

    @GameTest(template = T)
    public static void hostile_breeze_long_jump_native(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        clear(h, 1, 2, 1, 5, 6, 5);
        Breeze breeze = EntityType.BREEZE.create(level);
        breeze.getAttribute(Attributes.FOLLOW_RANGE).setBaseValue(30.0);
        breeze.moveTo(h.absoluteVec(new Vec3(3.5, 2.0, 3.5)));
        Zombie far = EntityType.ZOMBIE.create(level);
        far.moveTo(breeze.position().add(26.0, 0.0, 0.0));
        Class<?>[] rangeTypes = types(Breeze.class, LivingEntity.class);
        check(!sw(ParityConfig.NATIVE_BREEZE_LONG_JUMP, true, () -> (boolean) call(LongJump.class, null, "outOfAggroRange", rangeTypes, breeze, far)),
            "a breeze with follow range 30 treated a target 26 blocks away as out of range");
        check(sw(ParityConfig.NATIVE_BREEZE_LONG_JUMP, false, () -> (boolean) call(LongJump.class, null, "outOfAggroRange", rangeTypes, breeze, far)),
            "switch off: 1.21.1 uses a fixed 24");

        h.setBlock(new BlockPos(3, 2, 3), Blocks.HONEY_BLOCK);
        Breeze onHoney = EntityType.BREEZE.create(level);
        onHoney.moveTo(h.absoluteVec(new Vec3(3.5, 2.9375, 3.5)));
        Class<?>[] jumpTypes = types(ServerLevel.class, Breeze.class);
        check(!sw(ParityConfig.NATIVE_BREEZE_LONG_JUMP, true, () -> (boolean) call(LongJump.class, null, "canJumpFromCurrentPosition", jumpTypes, level, onHoney)),
            "a breeze long-jumped from a honey block");
        check(sw(ParityConfig.NATIVE_BREEZE_LONG_JUMP, false, () -> (boolean) call(LongJump.class, null, "canJumpFromCurrentPosition", jumpTypes, level, onHoney)),
            "switch off: 1.21.1 has no honey rule");
        h.setBlock(new BlockPos(3, 2, 3), Blocks.AIR);

        Breeze jumper = EntityType.BREEZE.create(level);
        jumper.moveTo(h.absoluteVec(new Vec3(3.5, 2.0, 3.5)));
        jumper.addEffect(new MobEffectInstance(MobEffects.JUMP, 200, 1));
        Vec3 target = jumper.position().add(2.0, 0.0, 0.0);
        Class<?>[] vecTypes = types(Breeze.class, RandomSource.class, Vec3.class);
        Optional<Vec3> on = sw(ParityConfig.NATIVE_BREEZE_LONG_JUMP, true,
            () -> call(LongJump.class, null, "calculateOptimalJumpVector", vecTypes, jumper, RandomSource.create(11L), target));
        Optional<Vec3> off = sw(ParityConfig.NATIVE_BREEZE_LONG_JUMP, false,
            () -> call(LongJump.class, null, "calculateOptimalJumpVector", vecTypes, jumper, RandomSource.create(11L), target));
        check(on.isPresent() && off.isPresent(), "test setup: no jump vector");
        double bonus = on.get().y - off.get().y;
        double expected = off.get().normalize().y * jumper.getJumpBoostPower();
        check(Math.abs(bonus - expected) < 1e-6 && bonus > 0.0, "the Jump Boost bonus should be " + expected + ", got " + bonus);
        h.succeed();
    }

    // ---------------------------------------------------------------- HOS-P10, P11, S02, P15





    @GameTest(template = T)
    public static void hostile_spawn_placement_breeze_on_ground(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        clear(h, 1, 2, 1, 5, 4, 5);
        BlockPos air = h.absolutePos(new BlockPos(2, 4, 2));
        check(!sw(ParityConfig.NATIVE_HOSTILE_SPAWN_PLACEMENTS, true, () -> SpawnPlacements.isSpawnPositionOk(EntityType.BREEZE, level, air)),
            "a breeze may spawn naturally in mid-air (native: on the ground)");
        check(sw(ParityConfig.NATIVE_HOSTILE_SPAWN_PLACEMENTS, false, () -> SpawnPlacements.isSpawnPositionOk(EntityType.BREEZE, level, air)),
            "switch off: 1.21.1 has no breeze placement");
        h.setBlock(new BlockPos(2, 3, 2), Blocks.STONE);
        check(sw(ParityConfig.NATIVE_HOSTILE_SPAWN_PLACEMENTS, true, () -> SpawnPlacements.isSpawnPositionOk(EntityType.BREEZE, level, air)),
            "a breeze may not spawn on solid ground");
        h.succeed();
    }

    // ---------------------------------------------------------------- HOS-P17 (animation states)

    private static boolean[] breezeAnimations(GameTestHelper h) {
        Breeze breeze = h.spawnWithNoFreeWill(EntityType.BREEZE, new Vec3(3.5, 2.0, 3.5));
        breeze.setPose(net.minecraft.world.entity.Pose.LONG_JUMPING);
        breeze.tick();
        boolean[] result = {breeze.idle.isStarted(), breeze.longJump.isStarted()};
        breeze.discard();
        return result;
    }

    @GameTest(template = T)
    public static void hostile_breeze_idle_and_jump_animations(GameTestHelper h) {
        clear(h, 1, 2, 1, 5, 4, 5);
        boolean[] on = sw(ParityConfig.NATIVE_BREEZE_ANIMATIONS, true, () -> breezeAnimations(h));
        check(on[0] && on[1], "the breeze does not start its idle and long-jump animations");
        boolean[] off = sw(ParityConfig.NATIVE_BREEZE_ANIMATIONS, false, () -> breezeAnimations(h));
        check(!off[0] && !off[1], "switch off: 1.21.1 never starts them");
        h.succeed();
    }
}
