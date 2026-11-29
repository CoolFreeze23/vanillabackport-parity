package com.coolfreeze23.vbparity.animals.bee;

import static com.coolfreeze23.vbparity.animals.AnimalsTest.check;
import static com.coolfreeze23.vbparity.animals.AnimalsTest.run;
import static com.coolfreeze23.vbparity.animals.AnimalsTest.with;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.animal.Bee;
import net.minecraft.world.entity.animal.Parrot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CaveVines;
import net.minecraft.world.level.block.entity.BeehiveBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.treedecorators.BeehiveDecorator;
import net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecorator;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Native bee foraging, bee interactions, flying drag, nest shuffle and follow ranges (vanilla/animals, bee slice). */
@GameTestHolder("vbparity")
@PrefixGameTestTemplate(false)
public class AnimalsBeeGameTests {
    private static final String T = "flora_empty";

    private static Object get(Object target, Class<?> owner, String name) {
        try {
            Field f = owner.getDeclaredField(name);
            f.setAccessible(true);
            return f.get(target);
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException(e);
        }
    }

    private static void set(Object target, Class<?> owner, String name, Object value) {
        try {
            Field f = owner.getDeclaredField(name);
            f.setAccessible(true);
            f.set(target, value);
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException(e);
        }
    }

    private static Object call(Object target, Class<?> owner, String name, Class<?>[] types, Object... args) {
        try {
            Method m = owner.getDeclaredMethod(name, types);
            m.setAccessible(true);
            return m.invoke(target, args);
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException(e);
        }
    }

    private static Goal goal(Mob mob, String simpleName) {
        for (WrappedGoal wrapped : mob.goalSelector.getAvailableGoals()) {
            if (wrapped.getGoal().getClass().getName().endsWith(simpleName)) {
                return wrapped.getGoal();
            }
        }
        throw new IllegalStateException("no " + simpleName);
    }

    private static Bee bee(GameTestHelper helper, BlockPos pos) {
        Bee bee = helper.spawn(EntityType.BEE, pos);
        bee.setNoAi(true);
        return bee;
    }

    private static void floor(GameTestHelper helper, int y) {
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                helper.setBlock(x, y, z, Blocks.STONE);
            }
        }
    }

    /** PAS-FA-02 and PAS-FA-03: known-flower delay, 48-block range, travel goals draw nothing. */
    @GameTest(template = T)
    public static void animals_bee_known_flower_and_range(GameTestHelper helper) {
        for (boolean on : new boolean[] {true, false}) {
            run(ParityConfig.NATIVE_BEE_FORAGING, on, () -> {
                Bee bee = bee(helper, new BlockPos(2, 2, 2));
                set(bee, Bee.class, "ticksWithoutNectarSinceExitingHive", 1000);
                Object known = get(bee, Bee.class, "goToKnownFlowerGoal");
                boolean wants = (Boolean) call(known, known.getClass(), "wantsToGoToKnownFlower", new Class<?>[0]);
                check(wants == on, "wantsToGoToKnownFlower after 1000 ticks was " + wants + " with the switch " + on);
                BlockPos far = bee.blockPosition().east(40);
                boolean tooFar = (Boolean) call(bee, Bee.class, "isTooFarAway", new Class<?>[] {BlockPos.class}, far);
                check(tooFar != on, "isTooFarAway(40) was " + tooFar + " with the switch " + on);
                bee.discard();
            });
        }
        run(ParityConfig.NATIVE_BEE_FORAGING, true, () -> {
            for (int i = 0; i < 10; i++) {
                Bee bee = bee(helper, new BlockPos(2, 2, 2));
                Object hive = get(bee, Bee.class, "goToHiveGoal");
                Object known = get(bee, Bee.class, "goToKnownFlowerGoal");
                check((Integer) get(hive, hive.getClass(), "travellingTicks") == 0, "native hive goal starts at 0");
                check((Integer) get(known, known.getClass(), "travellingTicks") == 0, "native flower goal starts at 0");
                bee.discard();
            }
        });
        run(ParityConfig.NATIVE_BEE_FORAGING, false, () -> {
            boolean anyDraw = false;
            for (int i = 0; i < 10; i++) {
                Bee bee = bee(helper, new BlockPos(2, 2, 2));
                Object hive = get(bee, Bee.class, "goToHiveGoal");
                anyDraw |= (Integer) get(hive, hive.getClass(), "travellingTicks") != 0;
                bee.discard();
            }
            check(anyDraw, "1.21.1 hive goal draws its start ticks");
        });
        helper.succeed();
    }

    /** PAS-FA-04: native search skips a flower sealed in glass, and only #bee_attractive counts. */
    @GameTest(template = T)
    public static void animals_bee_flower_search_reachable(GameTestHelper helper) {
        floor(helper, 0);
        BlockPos flower = new BlockPos(8, 2, 8);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (dx != 0 || dy != 0 || dz != 0) {
                        helper.setBlock(flower.offset(dx, dy, dz), Blocks.GLASS);
                    }
                }
            }
        }
        helper.setBlock(flower.below(), Blocks.GRASS_BLOCK);
        helper.setBlock(flower, Blocks.POPPY);
        for (boolean on : new boolean[] {true, false}) {
            run(ParityConfig.NATIVE_BEE_FORAGING, on, () -> {
                Bee bee = helper.spawn(EntityType.BEE, new BlockPos(5, 3, 8));
                Object pollinate = get(bee, Bee.class, "beePollinateGoal");
                @SuppressWarnings("unchecked")
                Optional<BlockPos> found = (Optional<BlockPos>) call(pollinate, pollinate.getClass(), "findNearbyFlower", new Class<?>[0]);
                check(found.isPresent() != on, "sealed flower found=" + found.isPresent() + " with the switch " + on);
                bee.discard();
            });
        }
        check(BeeForaging.attractsBees(Blocks.POPPY.defaultBlockState()), "poppy attracts bees");
        check(!BeeForaging.attractsBees(Blocks.SHORT_GRASS.defaultBlockState()), "grass does not");
        helper.succeed();
    }

    /** PAS-FA-05: glow berries count toward the crop cap and need a bone-meal target. */
    @GameTest(template = T)
    public static void animals_bee_glow_berries_count(GameTestHelper helper) {
        RandomSource zero = new net.minecraft.world.level.levelgen.LegacyRandomSource(0L) {
            @Override
            public int nextInt(int bound) {
                return 0;
            }
        };
        int[] grown = new int[2];
        boolean[] berries = new boolean[2];
        int i = 0;
        for (boolean on : new boolean[] {true, false}) {
            int idx = i++;
            run(ParityConfig.NATIVE_BEE_FORAGING, on, () -> {
                int x = 3 + idx * 6;
                helper.setBlock(x, 5, 3, Blocks.STONE);
                helper.setBlock(x, 4, 3, Blocks.CAVE_VINES.defaultBlockState().setValue(CaveVines.BERRIES, false));
                Bee bee = bee(helper, new BlockPos(x, 6, 3));
                bee.moveTo(helper.absoluteVec(new Vec3(x + 0.5, 6.5, 3.5)));
                set(bee, Entity.class, "random", zero);
                Goal grow = goal(bee, "BeeGrowCropGoal");
                grow.tick();
                grown[idx] = (Integer) get(bee, Bee.class, "numCropsGrownSincePollination");
                berries[idx] = helper.getBlockState(new BlockPos(x, 4, 3)).getValue(CaveVines.BERRIES);
                bee.discard();
            });
        }
        check(berries[0] && berries[1], "the vine grew berries in both cases");
        check(grown[0] == 1, "native counts the berries toward the cap: " + grown[0]);
        check(grown[1] == 0, "1.21.1 does not count them: " + grown[1]);
        helper.succeed();
    }

    /** PAS-FA-06: native bees avoid only the fire block itself. */
    @GameTest(template = T)
    public static void animals_bee_fire_malus(GameTestHelper helper) {
        float on = with(ParityConfig.NATIVE_BEE_FORAGING, true, () -> {
            Bee b = bee(helper, new BlockPos(2, 2, 2));
            float m = b.getPathfindingMalus(PathType.DANGER_FIRE);
            check(b.getPathfindingMalus(PathType.DAMAGE_FIRE) < 0.0F, "fire itself still forbidden");
            b.discard();
            return m;
        });
        float off = with(ParityConfig.NATIVE_BEE_FORAGING, false, () -> {
            Bee b = bee(helper, new BlockPos(2, 2, 2));
            float m = b.getPathfindingMalus(PathType.DANGER_FIRE);
            b.discard();
            return m;
        });
        check(on == 16.0F, "native fire-neighbour malus 16, was " + on);
        check(off == -1.0F, "1.21.1 fire-neighbour malus -1, was " + off);
        helper.succeed();
    }

    /** PAS-FA-07: light rain (level 0.1, below 1.21.1's 0.2 threshold) sends native bees home and keeps them in. */
    @GameTest(template = T)
    public static void animals_bee_light_rain(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        float rain = level.getRainLevel(1.0F);
        long dayTime = level.getDayTime();
        try {
            level.setDayTime(1000L);
            level.setRainLevel(0.1F);
            check(!level.isRaining(), "rain level 0.1 is not isRaining");
            for (boolean on : new boolean[] {true, false}) {
                run(ParityConfig.NATIVE_BEE_FORAGING, on, () -> {
                    Bee bee = bee(helper, new BlockPos(2, 2, 2));
                    boolean wants = (Boolean) call(bee, Bee.class, "wantsToEnterHive", new Class<?>[0]);
                    check(wants == on, "wantsToEnterHive in light rain was " + wants + " with the switch " + on);
                    bee.discard();

                    BlockPos hivePos = new BlockPos(10, 2, 10);
                    helper.setBlock(hivePos, Blocks.BEEHIVE);
                    BeehiveBlockEntity hive = (BeehiveBlockEntity) helper.getBlockEntity(hivePos);
                    Bee inside = helper.spawn(EntityType.BEE, hivePos.above(2));
                    hive.addOccupant(inside);
                    BlockState state = helper.getBlockState(hivePos);
                    @SuppressWarnings("unchecked")
                    List<Entity> out = (List<Entity>) call(hive, BeehiveBlockEntity.class, "releaseAllOccupants",
                        new Class<?>[] {BlockState.class, BeehiveBlockEntity.BeeReleaseStatus.class}, state, BeehiveBlockEntity.BeeReleaseStatus.BEE_RELEASED);
                    check(out.isEmpty() == on, "hive released " + out.size() + " bees in light rain with the switch " + on);
                    out.forEach(Entity::discard);
                    helper.setBlock(hivePos, Blocks.AIR);
                });
            }
        } finally {
            level.setRainLevel(rain);
            level.setDayTime(dayTime);
        }
        helper.succeed();
    }

    /** PAS-FA-17: a leashed bee entering a hive drops the lead. */
    @GameTest(template = T)
    public static void animals_bee_hive_drops_lead(GameTestHelper helper) {
        int x = 2;
        for (boolean on : new boolean[] {true, false}) {
            int hx = x;
            x += 7;
            run(ParityConfig.NATIVE_BEE_FORAGING, on, () -> {
                BlockPos hivePos = new BlockPos(hx, 2, 4);
                helper.setBlock(hivePos, Blocks.BEEHIVE);
                BeehiveBlockEntity hive = (BeehiveBlockEntity) helper.getBlockEntity(hivePos);
                Bee bee = bee(helper, hivePos.above(2));
                Bee holder = bee(helper, hivePos.above(3));
                bee.setLeashedTo(holder, true);
                hive.addOccupant(bee);
                AABB box = new AABB(helper.absolutePos(hivePos)).inflate(4.0);
                boolean lead = helper.getLevel().getEntitiesOfClass(ItemEntity.class, box, e -> e.getItem().is(Items.LEAD)).size() == 1;
                check(lead == on, "lead dropped=" + lead + " with the switch " + on);
                holder.discard();
            });
        }
        helper.succeed();
    }

    /** PAS-FA-09: a wither rose is used up and withers the bee instead of breeding it. */
    @GameTest(template = T)
    public static void animals_bee_wither_rose(GameTestHelper helper) {
        for (boolean on : new boolean[] {true, false}) {
            run(ParityConfig.NATIVE_BEE_FLOWER_EFFECTS, on, () -> {
                Bee bee = bee(helper, new BlockPos(3, 2, 3));
                Player player = helper.makeMockPlayer(GameType.SURVIVAL);
                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WITHER_ROSE, 2));
                bee.mobInteract(player, InteractionHand.MAIN_HAND);
                check(bee.hasEffect(MobEffects.WITHER) == on, "wither effect with the switch " + on);
                check(bee.isInLove() != on, "in love=" + bee.isInLove() + " with the switch " + on);
                check(player.getItemInHand(InteractionHand.MAIN_HAND).getCount() == 1, "one rose used");
                bee.discard();
            });
        }
        helper.succeed();
    }

    /** PAS-FA-10: the golden dandelion is not bee food (already GARDEN-16); checked here so it stays that way. */
    @GameTest(template = T)
    public static void animals_bee_golden_dandelion_not_food(GameTestHelper helper) {
        Bee bee = bee(helper, new BlockPos(3, 2, 3));
        ItemStack golden = new ItemStack(com.coolfreeze23.vbparity.etrade.golden.GoldenDandelion.item());
        if (!golden.isEmpty()) {
            check(!bee.isFood(golden), "golden dandelion is not bee food");
        }
        check(bee.isFood(new ItemStack(Items.POPPY)), "poppy is bee food");
        bee.discard();
        helper.succeed();
    }

    /** PAS-FA-11: an explosion hitting a hive angers nearby bees at a player in range. */
    @GameTest(template = T)
    public static void animals_bee_explosion_angers(GameTestHelper helper) {
        for (boolean on : new boolean[] {true, false}) {
            run(ParityConfig.NATIVE_BEEHIVE_EXPLOSION_ANGER, on, () -> {
                BlockPos hivePos = new BlockPos(8, 2, 8);
                helper.setBlock(hivePos, Blocks.BEEHIVE);
                Bee bee = helper.spawn(EntityType.BEE, new BlockPos(5, 2, 5));
                ServerPlayer player = helper.makeMockServerPlayerInLevel();
                player.moveTo(helper.absoluteVec(new Vec3(9.5, 2.0, 9.5)));
                BlockPos abs = helper.absolutePos(hivePos);
                Explosion explosion = new Explosion(helper.getLevel(), null, abs.getX(), abs.getY(), abs.getZ(), 1.0F, false, Explosion.BlockInteraction.KEEP);
                helper.getBlockState(hivePos).onExplosionHit(helper.getLevel(), abs, explosion, (stack, pos) -> { });
                check((bee.getTarget() == player) == on, "bee target " + bee.getTarget() + " with the switch " + on);
                bee.discard();
                player.discard();
                helper.setBlock(hivePos, Blocks.AIR);
            });
        }
        helper.succeed();
    }

    /** PAS-FA-18: on the ground a bee or parrot keeps 0.91 of its vertical speed (1.21.1: 0.6 * 0.91). */
    @GameTest(template = T)
    public static void animals_bee_ground_vertical_drag(GameTestHelper helper) {
        floor(helper, 0);
        for (EntityType<? extends Mob> type : List.<EntityType<? extends Mob>>of(EntityType.BEE, EntityType.PARROT)) {
            double[] dy = new double[2];
            int i = 0;
            for (boolean on : new boolean[] {true, false}) {
                int idx = i++;
                run(ParityConfig.NATIVE_FLYING_DRAG, on, () -> {
                    Mob mob = helper.spawn(type, new BlockPos(4 + idx * 4, 1, 4));
                    mob.setOnGround(true);
                    mob.setNoGravity(true);
                    mob.setDeltaMovement(0.0, 0.2, 0.0);
                    mob.travel(Vec3.ZERO);
                    dy[idx] = mob.getDeltaMovement().y;
                    mob.discard();
                });
            }
            check(Math.abs(dy[0] - 0.2 * 0.91) < 1.0E-5, type + " native vertical speed " + dy[0]);
            check(Math.abs(dy[1] - 0.2 * 0.6 * 0.91) < 1.0E-5, type + " 1.21.1 vertical speed " + dy[1]);
        }
        helper.succeed();
    }

    /** PAS-FA-20: the nest side comes from the decorator random, so the same seed gives the same nest. */
    @GameTest(template = T)
    public static void animals_bee_nest_shuffle_seeded(GameTestHelper helper) {
        BlockPos base = helper.absolutePos(new BlockPos(8, 1, 8));
        Set<BlockPos> logs = new HashSet<>();
        for (int y = 0; y < 5; y++) {
            logs.add(base.above(y));
        }
        BeehiveDecorator decorator = new BeehiveDecorator(1.0F);
        java.util.function.Function<Long, BlockPos> place = seed -> {
            List<BlockPos> placed = new ArrayList<>();
            TreeDecorator.Context context = new TreeDecorator.Context(helper.getLevel(), (pos, state) -> placed.add(pos.immutable()),
                RandomSource.create(seed), logs, new HashSet<>(), new HashSet<>());
            decorator.place(context);
            return placed.isEmpty() ? null : placed.get(0);
        };
        run(ParityConfig.NATIVE_WORLDGEN_NEST_SHUFFLE, true, () -> {
            for (long seed = 0; seed < 10; seed++) {
                BlockPos a = place.apply(seed);
                check(a != null && a.equals(place.apply(seed)), "same seed, same nest (seed " + seed + ")");
            }
        });
        run(ParityConfig.NATIVE_WORLDGEN_NEST_SHUFFLE, false, () -> {
            boolean differs = false;
            for (int k = 0; k < 20 && !differs; k++) {
                BlockPos a = place.apply(7L);
                differs = a != null && !a.equals(place.apply(7L));
            }
            check(differs, "1.21.1 shuffles without the seed");
        });
        helper.succeed();
    }

    /** PAS-DS-02: follow range 16 for bee, allay, llama and trader llama; saves convert both ways. */
    @GameTest(template = T)
    public static void animals_bee_follow_ranges(GameTestHelper helper) {
        List<EntityType<? extends Mob>> types = List.of(EntityType.BEE, EntityType.ALLAY, EntityType.LLAMA, EntityType.TRADER_LLAMA);
        double[] legacy = {48.0, 48.0, 40.0, 40.0};
        for (int i = 0; i < types.size(); i++) {
            EntityType<? extends Mob> type = types.get(i);
            double old = legacy[i];
            CompoundTag saved = with(ParityConfig.NATIVE_FOLLOW_RANGES, true, () -> {
                Mob mob = helper.spawn(type, new BlockPos(3, 2, 3));
                check(mob.getAttributeBaseValue(Attributes.FOLLOW_RANGE) == 16.0, type + " native follow range 16");
                CompoundTag tag = mob.saveWithoutId(new CompoundTag());
                mob.discard();
                return tag;
            });
            run(ParityConfig.NATIVE_FOLLOW_RANGES, false, () -> {
                Mob mob = helper.spawn(type, new BlockPos(3, 2, 3));
                check(mob.getAttributeBaseValue(Attributes.FOLLOW_RANGE) == old, type + " 1.21.1 follow range " + old);
                mob.load(saved);
                check(mob.getAttributeBaseValue(Attributes.FOLLOW_RANGE) == old, type + " native save loads as " + old + " with the switch off");
                mob.discard();
            });
        }
        helper.succeed();
    }
}
