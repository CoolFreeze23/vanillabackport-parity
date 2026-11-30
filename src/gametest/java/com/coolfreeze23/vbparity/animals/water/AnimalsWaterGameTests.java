package com.coolfreeze23.vbparity.animals.water;

import static com.coolfreeze23.vbparity.animals.AnimalsTest.check;
import static com.coolfreeze23.vbparity.animals.AnimalsTest.run;

import com.coolfreeze23.vbparity.animals.water.mixin.access.WaterMobGoalsAccessor;
import com.coolfreeze23.vbparity.etrade.golden.AgeLock;
import com.coolfreeze23.vbparity.etrade.golden.AgeLockable;
import com.coolfreeze23.vbparity.etrade.golden.GoldenDandelion;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.mojang.authlib.GameProfile;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.goal.BreathAirGoal;
import net.minecraft.world.entity.ai.goal.FollowBoatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.animal.Dolphin;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.animal.Salmon;
import net.minecraft.world.entity.animal.Squid;
import net.minecraft.world.entity.animal.axolotl.Axolotl;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MobBucketItem;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.PlayLevelSoundEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Native 26.2 squid, glow squid, dolphin, salmon and bucket behaviour (vanilla/animals, water slice). */
@GameTestHolder("vbparity")
@PrefixGameTestTemplate(false)
public class AnimalsWaterGameTests {
    private static final String T = "flora_empty";
    private static boolean capturingSounds;
    private static final AtomicInteger AXOLOTL_IDLE = new AtomicInteger();

    static {
        NeoForge.EVENT_BUS.addListener((PlayLevelSoundEvent.AtPosition event) -> {
            if (capturingSounds && event.getSound() != null) {
                SoundEvent sound = event.getSound().value();
                if (sound == SoundEvents.AXOLOTL_IDLE_AIR || sound == SoundEvents.AXOLOTL_IDLE_WATER) {
                    AXOLOTL_IDLE.incrementAndGet();
                }
            }
        });
    }

    private static void fillWater(GameTestHelper helper, int x1, int y1, int z1, int x2, int y2, int z2) {
        for (int x = x1; x <= x2; x++) {
            for (int y = y1; y <= y2; y++) {
                for (int z = z1; z <= z2; z++) {
                    helper.setBlock(x, y, z, Blocks.WATER);
                }
            }
        }
    }

    private static FakePlayer player(GameTestHelper helper, ItemStack held) {
        FakePlayer player = FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "vbp-water-test"));
        player.setGameMode(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, held);
        return player;
    }

    @SuppressWarnings({"deprecation", "OverrideOnly"})
    private static SpawnGroupData finalize(GameTestHelper helper, Mob mob, SpawnGroupData data) {
        ServerLevel level = helper.getLevel();
        return mob.finalizeSpawn(level, level.getCurrentDifficultyAt(mob.blockPosition()), MobSpawnType.NATURAL, data);
    }

    private static <E extends Mob> E create(GameTestHelper helper, EntityType<E> type) {
        E mob = type.create(helper.getLevel());
        Vec3 pos = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(8, 2, 8)));
        mob.moveTo(pos.x, pos.y, pos.z, 0.0F, 0.0F);
        return mob;
    }

    private static boolean near(double a, double b) {
        return Math.abs(a - b) < 1.0E-4;
    }

    // ---- PAS-GW-04 ----

    @GameTest(template = T)
    public static void animals_water_baby_group_roll(GameTestHelper helper) {
        run(ParityConfig.NATIVE_WATER_CREATURE_BABIES, true, () -> {
            SpawnGroupData squidData = finalize(helper, create(helper, EntityType.SQUID), null);
            check(squidData instanceof AgeableMob.AgeableMobGroupData d && near(d.getBabySpawnChance(), 0.05F) && d.getGroupSize() == 1,
                "squid group data is native AgeableMobGroupData(0.05) after the first member");
            SpawnGroupData dolphinData = finalize(helper, create(helper, EntityType.DOLPHIN), null);
            check(dolphinData instanceof AgeableMob.AgeableMobGroupData d && near(d.getBabySpawnChance(), 0.1F),
                "dolphin group data is native AgeableMobGroupData(0.1)");
            check(!create(helper, EntityType.SQUID).isBaby(), "a lone squid is an adult");
            for (EntityType<? extends Mob> type : List.<EntityType<? extends Mob>>of(EntityType.SQUID, EntityType.GLOW_SQUID, EntityType.DOLPHIN)) {
                AgeableMob.AgeableMobGroupData sure = new AgeableMob.AgeableMobGroupData(1.0F);
                sure.increaseGroupSizeByOne();
                Mob second = create(helper, type);
                finalize(helper, second, sure);
                check(second.isBaby(), type + ": the second member of a chance-1 group is a baby");
            }
        });
        run(ParityConfig.NATIVE_WATER_CREATURE_BABIES, false, () -> {
            AgeableMob.AgeableMobGroupData sure = new AgeableMob.AgeableMobGroupData(1.0F);
            sure.increaseGroupSizeByOne();
            Squid squid = create(helper, EntityType.SQUID);
            finalize(helper, squid, sure);
            check(!squid.isBaby(), "switch off: no squid babies");
            check(finalize(helper, create(helper, EntityType.DOLPHIN), null) == null, "switch off: dolphins get no group data");
        });
        helper.succeed();
    }

    @GameTest(template = T)
    public static void animals_water_baby_dimensions(GameTestHelper helper) {
        run(ParityConfig.NATIVE_WATER_CREATURE_BABIES, true, () -> {
            for (EntityType<? extends Mob> type : List.<EntityType<? extends Mob>>of(EntityType.SQUID, EntityType.GLOW_SQUID)) {
                Mob squid = create(helper, type);
                squid.setBaby(true);
                squid.refreshDimensions();
                check(squid.isBaby(), type + " can be a baby");
                check(near(squid.getBbWidth(), 0.5F) && near(squid.getBbHeight(), 0.5F) && near(squid.getEyeHeight(), 0.37F),
                    type + " baby box 0.5x0.5 eye 0.37, got " + squid.getBbWidth() + "x" + squid.getBbHeight() + " eye " + squid.getEyeHeight());
            }
            Dolphin dolphin = create(helper, EntityType.DOLPHIN);
            dolphin.setBaby(true);
            dolphin.refreshDimensions();
            check(near(dolphin.getBbWidth(), 0.9F * 0.65F) && near(dolphin.getBbHeight(), 0.6F * 0.65F) && near(dolphin.getEyeHeight(), 0.09375F),
                "baby dolphin box 0.585x0.39 eye 0.09375, got " + dolphin.getBbWidth() + "x" + dolphin.getBbHeight() + " eye " + dolphin.getEyeHeight());
            check(near(dolphin.getAgeScale(), 0.65F), "baby dolphin age scale 0.65");
        });
        run(ParityConfig.NATIVE_WATER_CREATURE_BABIES, false, () -> {
            Squid squid = create(helper, EntityType.SQUID);
            squid.setBaby(true);
            squid.refreshDimensions();
            check(!squid.isBaby() && near(squid.getBbWidth(), 0.8F), "switch off: setBaby does nothing, adult box");
        });
        helper.succeed();
    }

    @GameTest(template = T)
    public static void animals_water_baby_grows_and_saves(GameTestHelper helper) {
        Squid squid = helper.spawnWithNoFreeWill(EntityType.SQUID, new BlockPos(3, 2, 3));
        run(ParityConfig.NATIVE_WATER_CREATURE_BABIES, true, () -> {
            WaterBaby baby = (WaterBaby) squid;
            baby.vbp$setAge(-1);
            check(squid.isBaby(), "age -1 is a baby");
            squid.aiStep();
            check(!squid.isBaby() && baby.vbp$getAge() == 0, "a baby squid grows up in aiStep");

            baby.vbp$setAge(-500);
            ((AgeLockable) squid).vbp$setAgeLocked(true);
            CompoundTag tag = squid.saveWithoutId(new CompoundTag());
            check(tag.getInt("Age") == -500 && tag.getBoolean("AgeLocked") && tag.contains("ForcedAge"), "Age, ForcedAge and AgeLocked are saved");
            Squid loaded = EntityType.SQUID.create(helper.getLevel());
            loaded.load(tag);
            check(loaded.isBaby() && AgeLock.isAgeLocked(loaded), "a saved baby loads as a locked baby");
            loaded.aiStep();
            check(((WaterBaby) loaded).vbp$getAge() == -500, "a locked baby does not grow");
        });
        run(ParityConfig.NATIVE_WATER_CREATURE_BABIES, false, () -> {
            CompoundTag tag = new CompoundTag();
            squid.saveWithoutId(tag);
            tag.putInt("Age", -300);
            Squid loaded = EntityType.SQUID.create(helper.getLevel());
            loaded.load(tag);
            check(!loaded.isBaby(), "switch off: no baby");
            check(loaded.saveWithoutId(new CompoundTag()).getInt("Age") == -300, "switch off: the age is kept in the save");
        });
        squid.discard();
        helper.succeed();
    }

    @GameTest(template = T)
    public static void animals_water_spawn_egg_makes_baby(GameTestHelper helper) {
        for (boolean on : new boolean[]{true, false}) {
            run(ParityConfig.NATIVE_WATER_CREATURE_BABIES, on, () -> {
                Squid adult = helper.spawnWithNoFreeWill(EntityType.SQUID, new BlockPos(3, 2, 3));
                FakePlayer player = player(helper, new ItemStack(SpawnEggItem.byId(EntityType.SQUID)));
                adult.interact(player, InteractionHand.MAIN_HAND);
                List<Squid> babies = helper.getLevel().getEntitiesOfClass(Squid.class, adult.getBoundingBox().inflate(3.0), Squid::isBaby);
                check(on ? babies.size() == 1 : babies.isEmpty(), "spawn egg on an adult squid, switch " + on + ": babies " + babies.size());
                helper.getLevel().getEntitiesOfClass(Squid.class, adult.getBoundingBox().inflate(3.0)).forEach(Entity::discard);
            });
        }
        helper.succeed();
    }

    @GameTest(template = T)
    public static void animals_water_baby_dolphin_fish_and_attack(GameTestHelper helper) {
        Pig pig = helper.spawnWithNoFreeWill(EntityType.PIG, new BlockPos(1, 2, 1));
        run(ParityConfig.NATIVE_WATER_CREATURE_BABIES, true, () -> {
            Dolphin dolphin = helper.spawnWithNoFreeWill(EntityType.DOLPHIN, new BlockPos(4, 2, 4));
            check(dolphin.canAttack(pig), "an adult dolphin can attack");
            dolphin.setBaby(true);
            check(!dolphin.canAttack(pig), "a baby dolphin never attacks");
            dolphin.interact(player(helper, new ItemStack(Items.COD)), InteractionHand.MAIN_HAND);
            int age = ((WaterBaby) dolphin).vbp$getAge();
            check(age == -24000 + AgeableMob.getSpeedUpSecondsWhenFeeding(24000) * 20, "a fish ages a baby dolphin up, age " + age);
            check(!dolphin.gotFish(), "a fed baby dolphin does not get the treasure fish");
            dolphin.discard();
        });
        run(ParityConfig.NATIVE_WATER_CREATURE_BABIES, false, () -> {
            Dolphin dolphin = helper.spawnWithNoFreeWill(EntityType.DOLPHIN, new BlockPos(4, 2, 4));
            dolphin.setBaby(true);
            dolphin.interact(player(helper, new ItemStack(Items.COD)), InteractionHand.MAIN_HAND);
            check(dolphin.gotFish() && dolphin.canAttack(pig), "switch off: plain 1.21.1 dolphin");
            dolphin.discard();
        });
        helper.succeed();
    }

    @GameTest(template = T)
    public static void animals_water_golden_dandelion_locks_baby_squid(GameTestHelper helper) {
        if (!AgeLock.on()) {
            helper.succeed();
            return;
        }
        run(ParityConfig.NATIVE_WATER_CREATURE_BABIES, true, () -> {
            Squid squid = helper.spawnWithNoFreeWill(EntityType.SQUID, new BlockPos(3, 2, 3));
            squid.setBaby(true);
            ((WaterBaby) squid).vbp$setAge(-100);
            squid.interact(player(helper, new ItemStack(GoldenDandelion.item())), InteractionHand.MAIN_HAND);
            check(AgeLock.isAgeLocked(squid) && ((WaterBaby) squid).vbp$getAge() == AgeableMob.BABY_START_AGE,
                "the golden dandelion locks a baby squid and resets its age");
            squid.aiStep();
            check(((WaterBaby) squid).vbp$getAge() == AgeableMob.BABY_START_AGE, "a locked baby squid stays put");
            squid.discard();
        });
        helper.succeed();
    }

    // ---- PAS-GW-05 ----

    @GameTest(template = T)
    public static void animals_water_salmon_sizes(GameTestHelper helper) {
        run(ParityConfig.NATIVE_SALMON_SIZES, true, () -> {
            for (SalmonSize size : SalmonSize.values()) {
                Salmon salmon = create(helper, EntityType.SALMON);
                CompoundTag tag = salmon.saveWithoutId(new CompoundTag());
                tag.putString("type", size.serializedName());
                salmon.load(tag);
                salmon.refreshDimensions();
                check(near(salmon.getBbWidth(), 0.7F * size.scale()) && near(salmon.getBbHeight(), 0.4F * size.scale()),
                    size + " salmon box, got " + salmon.getBbWidth() + "x" + salmon.getBbHeight());
                check(salmon.saveWithoutId(new CompoundTag()).getString("type").equals(size.serializedName()), size + " saved as type");
                ItemStack bucket = new ItemStack(Items.SALMON_BUCKET);
                salmon.saveToBucketTag(bucket);
                Salmon released = create(helper, EntityType.SALMON);
                // Native release: the bucket's salmon/size component, then the bucket entity data.
                com.coolfreeze23.vbparity.systems.component.type.VariantComponents.applyAll(released, bucket);
                released.loadFromBucketTag(bucket.getOrDefault(DataComponents.BUCKET_ENTITY_DATA, CustomData.EMPTY).copyTag());
                check(SalmonSize.of(released) == size, size + " survives the bucket");
            }
            boolean[] seen = new boolean[3];
            for (long seed = 0; seed < 40; seed++) {
                long mixed = seed * 0x9E3779B97F4A7C15L + 0x632BE59BD9B4E019L;
                Salmon salmon = create(helper, EntityType.SALMON);
                salmon.getRandom().setSeed(mixed);
                finalize(helper, salmon, null);
                SalmonSize expected = SalmonSize.roll(RandomSource.create(mixed).nextInt(95));
                check(SalmonSize.of(salmon) == expected, "seed " + seed + ": size " + SalmonSize.of(salmon) + ", native " + expected);
                seen[expected.id()] = true;
            }
            check(seen[0] && seen[1] && seen[2], "all three sizes rolled");
        });
        run(ParityConfig.NATIVE_SALMON_SIZES, false, () -> {
            Salmon salmon = create(helper, EntityType.SALMON);
            CompoundTag tag = salmon.saveWithoutId(new CompoundTag());
            tag.putString("type", "large");
            salmon.load(tag);
            salmon.refreshDimensions();
            check(near(salmon.getBbWidth(), 0.7F), "switch off: every salmon has the medium box");
            for (long seed = 0; seed < 10; seed++) {
                Salmon fresh = create(helper, EntityType.SALMON);
                finalize(helper, fresh, null);
                check(SalmonSize.of(fresh) == SalmonSize.MEDIUM, "switch off: no size roll");
            }
        });
        helper.succeed();
    }

    // ---- PAS-GW-10 ----

    @GameTest(template = T, timeoutTicks = 100)
    public static void animals_water_squid_swim_decays(GameTestHelper helper) {
        fillWater(helper, 1, 1, 1, 8, 8, 8);
        Squid squid = helper.spawnWithNoFreeWill(EntityType.SQUID, new BlockPos(4, 3, 4));
        helper.runAtTickTime(5, () -> {
            check(squid.isInWaterOrBubble(), "squid is in water");
            run(ParityConfig.NATIVE_SQUID_SWIM, true, () -> {
                squid.setMovementVector(0.0F, 0.0F, 0.0F);
                squid.tentacleMovement = 1.0F;
                squid.setDeltaMovement(0.5, 0.0, 0.0);
                squid.aiStep();
                check(squid.getDeltaMovement().x > 0.4, "mid-stroke a push is kept, vx " + squid.getDeltaMovement().x);
                squid.tentacleMovement = 4.0F;
                squid.setDeltaMovement(0.5, 0.0, 0.0);
                squid.aiStep();
                check(near(squid.getDeltaMovement().x, 0.45), "second half of the stroke decays by 0.9, vx " + squid.getDeltaMovement().x);
            });
            run(ParityConfig.NATIVE_SQUID_SWIM, false, () -> {
                squid.setMovementVector(0.0F, 0.0F, 0.0F);
                squid.tentacleMovement = 1.0F;
                squid.setDeltaMovement(0.5, 0.0, 0.0);
                squid.aiStep();
                check(squid.getDeltaMovement().x < 0.4, "switch off: the push is overwritten, vx " + squid.getDeltaMovement().x);
            });
            squid.discard();
            helper.succeed();
        });
    }

    // ---- PAS-GW-16 (a), (c) ----

    @GameTest(template = T)
    public static void animals_water_rng_sources(GameTestHelper helper) {
        run(ParityConfig.NATIVE_MOB_RNG_SOURCES, true, () -> {
            Squid squid = create(helper, EntityType.SQUID);
            RandomSource seeded = RandomSource.create(squid.getId());
            seeded.nextFloat();
            check(seeded.nextLong() != squid.getRandom().nextLong(), "a squid's random is not reseeded from its id");
            Squid xp = create(helper, EntityType.SQUID);
            xp.getRandom().setSeed(1234L);
            int reward = xp.getExperienceReward(helper.getLevel(), null);
            RandomSource expected = RandomSource.create(1234L);
            int expectedReward = 1 + expected.nextInt(3);
            check(reward == expectedReward && xp.getRandom().nextLong() == expected.nextLong(), "water-animal XP draws once from the mob's random");
        });
        run(ParityConfig.NATIVE_MOB_RNG_SOURCES, false, () -> {
            Squid squid = create(helper, EntityType.SQUID);
            RandomSource seeded = RandomSource.create(squid.getId());
            seeded.nextFloat();
            check(seeded.nextLong() == squid.getRandom().nextLong(), "switch off: 1.21.1 seeds the squid random with its id");
        });
        helper.succeed();
    }

    // ---- PAS-GW-07, 09, 11 ----

    private static List<Goal> goals(Mob mob) {
        return ((WaterMobGoalsAccessor) mob).vbp$waterGoalSelector().getAvailableGoals().stream().map(WrappedGoal::getGoal).toList();
    }

    @GameTest(template = T)
    public static void animals_water_dolphin_goals(GameTestHelper helper) {
        run(ParityConfig.NATIVE_DOLPHIN_AI, true, () -> {
            Dolphin dolphin = create(helper, EntityType.DOLPHIN);
            List<Goal> goals = goals(dolphin);
            check(goals.stream().noneMatch(g -> g instanceof FollowBoatGoal), "no 1.21.1 FollowBoatGoal");
            check(goals.stream().anyMatch(g -> g instanceof NativeFollowRiddenGoal f && f.followedType() == Boat.class), "native boat follow goal");
            Goal play = goals.stream().filter(g -> g.getClass().getName().endsWith("PlayWithItemsGoal")).findFirst().orElseThrow();
            check(play.getFlags().contains(Goal.Flag.MOVE), "item play has the MOVE flag");
        });
        run(ParityConfig.NATIVE_DOLPHIN_AI, false, () -> {
            Dolphin dolphin = create(helper, EntityType.DOLPHIN);
            List<Goal> goals = goals(dolphin);
            check(goals.stream().anyMatch(g -> g instanceof FollowBoatGoal), "switch off: FollowBoatGoal");
            Goal play = goals.stream().filter(g -> g.getClass().getName().endsWith("PlayWithItemsGoal")).findFirst().orElseThrow();
            check(play.getFlags().isEmpty(), "switch off: item play has no flags");
        });
        helper.succeed();
    }

    @GameTest(template = T)
    public static void animals_water_dolphin_follows_coasting_boat(GameTestHelper helper) {
        for (boolean on : new boolean[]{true, false}) {
            run(ParityConfig.NATIVE_DOLPHIN_AI, on, () -> {
                Dolphin dolphin = helper.spawn(EntityType.DOLPHIN, new BlockPos(4, 2, 4));
                dolphin.setNoAi(true);
                Boat boat = helper.spawn(EntityType.BOAT, new BlockPos(5, 2, 4));
                Player player = helper.makeMockPlayer(GameType.SURVIVAL);
                try {
                player.moveTo(boat.getX(), boat.getY(), boat.getZ());
                player.startRiding(boat, true);
                player.xxa = 0.0F;
                player.zza = 0.0F;
                player.xo = player.getX() - 0.3;
                player.zo = player.getZ();
                Goal follow = goals(dolphin).stream()
                    .filter(g -> g instanceof FollowBoatGoal || g instanceof NativeFollowRiddenGoal f && f.followedType() == Boat.class)
                    .findFirst().orElseThrow();
                boolean canUse = follow.canUse();
                check(canUse == on, "a dolphin follows a coasting boat (no input) only natively; switch " + on + ", canUse " + canUse);
                } finally {
                    player.stopRiding();
                    boat.discard();
                    dolphin.discard();
                }
            });
        }
        helper.succeed();
    }

    @GameTest(template = T)
    public static void animals_water_dolphin_boarding_cooldown(GameTestHelper helper) {
        for (boolean on : new boolean[]{true, false}) {
            run(ParityConfig.NATIVE_DOLPHIN_AI, on, () -> {
                Dolphin dolphin = helper.spawnWithNoFreeWill(EntityType.DOLPHIN, new BlockPos(4, 2, 4));
                Boat boat = helper.spawn(EntityType.BOAT, new BlockPos(5, 2, 4));
                check(dolphin.startRiding(boat), "a dolphin can board a boat");
                dolphin.stopRiding();
                boolean again = dolphin.startRiding(boat);
                check(again != on, "right after leaving, boarding again works only in 1.21.1; switch " + on + ", boarded " + again);
                dolphin.stopRiding();
                boat.discard();
                dolphin.discard();
            });
        }
        helper.succeed();
    }

    // ---- PAS-GW-08 ----

    @GameTest(template = T, timeoutTicks = 100)
    public static void animals_water_dolphin_breath_search(GameTestHelper helper) {
        fillWater(helper, 1, 1, 1, 8, 8, 8);
        Dolphin dolphin = helper.spawnWithNoFreeWill(EntityType.DOLPHIN, new BlockPos(4, 2, 4));
        helper.runAtTickTime(5, () -> {
            for (boolean on : new boolean[]{true, false}) {
                run(ParityConfig.NATIVE_DOLPHIN_AI, on, () -> {
                    dolphin.moveTo(Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(4, 2, 4))));
                    dolphin.setDeltaMovement(Vec3.ZERO);
                    dolphin.getNavigation().stop();
                    helper.setBlock(4, 3, 3, Blocks.AIR); // north column, one up
                    helper.setBlock(4, 5, 4, Blocks.AIR); // own column, three up
                    new BreathAirGoal(dolphin).start();
                    BlockPos target = dolphin.getNavigation().getTargetPos();
                    BlockPos nativeTarget = helper.absolutePos(new BlockPos(4, 6, 4));
                    BlockPos oldTarget = helper.absolutePos(new BlockPos(4, 4, 3));
                    check(on ? nativeTarget.equals(target) : oldTarget.equals(target),
                        "switch " + on + ": air search target " + target + " (native " + nativeTarget + ", 1.21.1 " + oldTarget + ")");
                    helper.setBlock(4, 3, 3, Blocks.WATER);
                    helper.setBlock(4, 5, 4, Blocks.WATER);
                });
            }
            dolphin.discard();
            helper.succeed();
        });
    }

    // ---- PAS-GW-06 ----

    @GameTest(template = T)
    public static void animals_water_bucket_drops_lead(GameTestHelper helper) {
        for (boolean on : new boolean[]{true, false}) {
            run(ParityConfig.NATIVE_BUCKET_DROPS_LEASH, on, () -> {
                Pig holder = helper.spawnWithNoFreeWill(EntityType.PIG, new BlockPos(1, 2, 1));
                Axolotl axolotl = helper.spawnWithNoFreeWill(EntityType.AXOLOTL, new BlockPos(3, 2, 3));
                axolotl.setLeashedTo(holder, true);
                FakePlayer player = player(helper, new ItemStack(Items.WATER_BUCKET));
                axolotl.interact(player, InteractionHand.MAIN_HAND);
                check(axolotl.isRemoved(), "the axolotl was bucketed");
                AABB box = new AABB(helper.absolutePos(BlockPos.ZERO)).inflate(16.0);
                List<ItemEntity> leads = helper.getLevel().getEntitiesOfClass(ItemEntity.class, box, e -> e.getItem().is(Items.LEAD));
                check(on ? leads.size() == 1 : leads.isEmpty(), "switch " + on + ": dropped leads " + leads.size());
                leads.forEach(Entity::discard);
                holder.discard();
            });
        }
        helper.succeed();
    }

    // ---- PAS-GW-15 ----

    @GameTest(template = T)
    public static void animals_water_bucket_release_sound_after_data(GameTestHelper helper) {
        BlockPos pos = helper.absolutePos(new BlockPos(3, 1, 3));
        for (boolean on : new boolean[]{true, false}) {
            for (boolean silent : new boolean[]{true, false}) {
                run(ParityConfig.NATIVE_BUCKET_RELEASE_ORDER, on, () -> {
                    ItemStack bucket = new ItemStack(Items.AXOLOTL_BUCKET);
                    CompoundTag data = new CompoundTag();
                    if (silent) {
                        data.putBoolean("Silent", true);
                    }
                    bucket.set(DataComponents.BUCKET_ENTITY_DATA, CustomData.of(data));
                    AXOLOTL_IDLE.set(0);
                    capturingSounds = true;
                    try {
                        ((MobBucketItem) Items.AXOLOTL_BUCKET).checkExtraContent(null, helper.getLevel(), bucket, pos);
                    } finally {
                        capturingSounds = false;
                    }
                    List<Axolotl> released = helper.getLevel().getEntitiesOfClass(Axolotl.class, new AABB(pos).inflate(3.0));
                    check(released.size() == 1 && released.get(0).isSilent() == silent, "one axolotl released, silent " + silent);
                    int sounds = AXOLOTL_IDLE.get();
                    int want = silent ? (on ? 0 : 1) : 1;
                    check(sounds == want, "switch " + on + ", silent " + silent + ": ambient sounds " + sounds + ", expected " + want);
                    released.forEach(Entity::discard);
                });
            }
        }
        helper.succeed();
    }
}
