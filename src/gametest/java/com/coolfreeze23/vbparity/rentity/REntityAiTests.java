package com.coolfreeze23.vbparity.rentity;

import static com.coolfreeze23.vbparity.rentity.RTest.check;
import static com.coolfreeze23.vbparity.rentity.RTest.withSwitch;

import com.blackgear.vanillabackport.common.level.entities.mob.animal.happy_ghast.HappyGhast;
import com.blackgear.vanillabackport.common.registries.entities.ModEntityTypes;
import com.blackgear.vanillabackport.common.registries.entities.ModSensorTypes;
import com.coolfreeze23.vbparity.VBParity;
import com.coolfreeze23.vbparity.garden.mixin.PathFinderAccessor;
import com.coolfreeze23.vbparity.garden.mixin.PathNavigationAccessor;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.systems.core.NativeAttributes;
import com.mojang.authlib.GameProfile;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.behavior.AnimalPanic;
import net.minecraft.world.entity.ai.behavior.FollowTemptation;
import net.minecraft.world.entity.ai.behavior.RandomStroll;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.entity.ai.goal.MoveThroughVillageGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.sensing.Sensor;
import net.minecraft.world.entity.ai.util.GoalUtils;
import net.minecraft.world.entity.ai.util.LandRandomPos;
import net.minecraft.world.entity.ai.util.RandomPos;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.Dolphin;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.animal.axolotl.Axolotl;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.entity.monster.Vindicator;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.PathNavigationRegion;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.PathfindingContext;
import net.minecraft.world.level.pathfinder.SwimNodeEvaluator;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Residual entity parity (findings/residual-entity.md): navigation, node evaluators, goals, behaviours, brains. */
@GameTestHolder(VBParity.MOD_ID)
@PrefixGameTestTemplate(false)
public class REntityAiTests {
    private static final String BOX = "vblocks_box";
    private static final String AIR = "ghast_big";

    private static <T extends Entity> T still(GameTestHelper h, EntityType<T> type, Vec3 pos) {
        T entity = h.spawn(type, pos);
        if (entity instanceof Mob mob) {
            mob.setNoAi(true);
        }
        return entity;
    }

    private static void fill(GameTestHelper h, net.minecraft.world.level.block.Block block, int x0, int y0, int z0, int x1, int y1, int z1) {
        for (int x = x0; x <= x1; x++) {
            for (int y = y0; y <= y1; y++) {
                for (int z = z0; z <= z1; z++) {
                    h.setBlock(x, y, z, block);
                }
            }
        }
    }

    private static PathNavigationRegion region(GameTestHelper h) {
        return new PathNavigationRegion(h.getLevel(), h.absolutePos(new BlockPos(-2, -1, -2)), h.absolutePos(new BlockPos(18, 13, 18)));
    }

    // ------------------------------------------------------------------ RES-ENT-N01

    private static int budgetAfterRangeBonus(GameTestHelper h, Vec3 pos, String id) {
        Zombie zombie = still(h, EntityType.ZOMBIE, pos);
        zombie.getAttribute(Attributes.FOLLOW_RANGE).addTransientModifier(
            new AttributeModifier(ResourceLocation.fromNamespaceAndPath(VBParity.MOD_ID, id), 20.0, AttributeModifier.Operation.ADD_VALUE));
        RTest.invoke(zombie, net.minecraft.world.entity.LivingEntity.class, "refreshDirtyAttributes", new Class<?>[0]);
        int nodes = ((PathFinderAccessor) ((PathNavigationAccessor) zombie.getNavigation()).vbparity$garden$pathFinder()).vbparity$garden$maxVisitedNodes();
        zombie.discard();
        return nodes;
    }

    @GameTest(template = BOX)
    public static void rent_path_budget_follows_range(GameTestHelper h) {
        int nodes = budgetAfterRangeBonus(h, new Vec3(3.5, 2, 3.5), "rentity_range");
        check(nodes == 880, "a zombie with follow range 55 visits " + nodes + " nodes, not 880");
        int off = withSwitch(ParityConfig.NATIVE_PATH_BUDGET, false, () -> budgetAfterRangeBonus(h, new Vec3(8.5, 2, 8.5), "rentity_range_off"));
        check(off == 560, "switch off: the budget follows the range (" + off + ")");
        h.succeed();
    }

    // ------------------------------------------------------------------ RES-ENT-N02

    @GameTest(template = BOX)
    public static void rent_path_length_floor_16(GameTestHelper h) {
        Vindicator vindicator = still(h, EntityType.VINDICATOR, new Vec3(1.5, 2, 1.5));
        vindicator.setOnGround(true);
        Zombie control = still(h, EntityType.ZOMBIE, new Vec3(1.5, 2, 3.5));
        control.setOnGround(true);
        Path reference = control.getNavigation().createPath(h.absolutePos(new BlockPos(14, 2, 3)), 0);
        check(reference != null && reference.canReach(), "test setup: a zombie cannot path 13 blocks either");
        int nodes = ((PathFinderAccessor) ((PathNavigationAccessor) vindicator.getNavigation()).vbparity$garden$pathFinder()).vbparity$garden$maxVisitedNodes();
        Path path = vindicator.getNavigation().createPath(h.absolutePos(new BlockPos(14, 2, 1)), 0);
        check(path != null && path.canReach(), "a vindicator (follow range 12) cannot path 13 blocks: "
            + (path == null ? "no path" : path.getNodeCount() + " nodes to " + path.getEndNode()) + ", budget " + nodes);
        h.succeed();
    }

    // ------------------------------------------------------------------ RES-ENT-N03

    @GameTest(template = BOX)
    public static void rent_recompute_waits_while_airborne(GameTestHelper h) {
        Zombie zombie = still(h, EntityType.ZOMBIE, new Vec3(2.5, 2, 2.5));
        zombie.setOnGround(true);
        PathNavigation navigation = zombie.getNavigation();
        BlockPos target = h.absolutePos(new BlockPos(12, 2, 12));
        check(navigation.moveTo(target.getX() + 0.5, target.getY(), target.getZ() + 0.5, 1.0), "no path");
        zombie.setOnGround(false);
        RTest.set(navigation, PathNavigation.class, "timeLastRecompute", h.getLevel().getGameTime() - 100L);
        navigation.recomputePath();
        check(navigation.getPath() != null, "a block update next to an airborne mob deleted its path");
        check((boolean) RTest.get(navigation, PathNavigation.class, "hasDelayedRecomputation"), "the recompute is not delayed");
        navigation.stop();
        h.succeed();
    }

    // ------------------------------------------------------------------ RES-ENT-N04 / N05 / N08

    @GameTest(template = BOX)
    public static void rent_wide_mob_diagonal(GameTestHelper h) {
        IronGolem golem = still(h, EntityType.IRON_GOLEM, new Vec3(3.5, 2, 3.5));
        WalkNodeEvaluator evaluator = new WalkNodeEvaluator();
        evaluator.prepare(region(h), golem);
        Node root = new Node(0, 1, 0);
        Node x = new Node(1, 1, 0);
        x.costMalus = 8.0F;
        x.type = PathType.WATER_BORDER;
        Node z = new Node(0, 1, 1);
        z.type = PathType.WALKABLE;
        boolean valid = (boolean) RTest.invoke(evaluator, WalkNodeEvaluator.class, "isDiagonalValid", new Class<?>[] {Node.class, Node.class, Node.class}, root, x, z);
        evaluator.done();
        check(!valid, "an iron golem cuts a diagonal past a costly side node");
        h.succeed();
    }

    @GameTest(template = BOX)
    public static void rent_big_mob_danger_cap(GameTestHelper h) {
        h.setBlock(5, 2, 4, Blocks.HONEY_BLOCK);
        IronGolem golem = still(h, EntityType.IRON_GOLEM, new Vec3(10.5, 2, 10.5));
        PathNavigationRegion region = region(h);
        WalkNodeEvaluator evaluator = new WalkNodeEvaluator();
        evaluator.prepare(region, golem);
        BlockPos node = h.absolutePos(new BlockPos(4, 2, 4));
        PathfindingContext context = new PathfindingContext(region, golem);
        java.util.Set<PathType> types = evaluator.getPathTypeWithinMobBB(context, node.getX(), node.getY(), node.getZ());
        PathType type = evaluator.getPathTypeOfMob(context, node.getX(), node.getY(), node.getZ(), golem);
        evaluator.done();
        h.setBlock(5, 2, 4, Blocks.AIR);
        h.setBlock(5, 3, 4, Blocks.AIR);
        check(golem.getPathfindingMalus(type) == 4.0F, "a golem next to honey pays " + golem.getPathfindingMalus(type) + " (" + type + "), not the capped 4; cells " + types);
        h.succeed();
    }

    @GameTest(template = BOX)
    public static void rent_waterlogged_neighbour_not_water_border(GameTestHelper h) {
        h.setBlock(5, 2, 4, Blocks.OAK_SLAB.defaultBlockState().setValue(BlockStateProperties.WATERLOGGED, true));
        Cow cow = still(h, EntityType.COW, new Vec3(10.5, 2, 10.5));
        BlockPos node = h.absolutePos(new BlockPos(4, 2, 4));
        PathType type = WalkNodeEvaluator.checkNeighbourBlocks(new PathfindingContext(h.getLevel(), cow), node.getX(), node.getY(), node.getZ(), PathType.WALKABLE);
        check(type == PathType.WALKABLE, "a node beside a waterlogged slab is " + type);
        PathType off = withSwitch(ParityConfig.NATIVE_NEIGHBOUR_PATH_TYPES, false,
            () -> WalkNodeEvaluator.checkNeighbourBlocks(new PathfindingContext(h.getLevel(), cow), node.getX(), node.getY(), node.getZ(), PathType.WALKABLE));
        check(off == PathType.WATER_BORDER, "switch off: NeoForge's water border is gone (" + off + ")");
        h.succeed();
    }

    // ------------------------------------------------------------------ RES-ENT-N06

    @GameTest(template = BOX)
    public static void rent_dolphin_plans_breach(GameTestHelper h) {
        h.setBlock(5, 2, 5, Blocks.WATER);
        Dolphin dolphin = still(h, EntityType.DOLPHIN, new Vec3(10.5, 2, 10.5));
        PathNavigationRegion region = region(h);
        SwimNodeEvaluator evaluator = new SwimNodeEvaluator(true);
        evaluator.prepare(region, dolphin);
        BlockPos air = h.absolutePos(new BlockPos(5, 3, 5));
        PathType type = evaluator.getPathTypeOfMob(new PathfindingContext(region, dolphin), air.getX(), air.getY(), air.getZ(), dolphin);
        evaluator.done();
        check(type == PathType.BREACH, "the air above water is " + type + " for a dolphin, not BREACH");
        h.succeed();
    }

    // ------------------------------------------------------------------ RES-ENT-N07

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static Object vbp$operation(String name) {
        try {
            return Enum.valueOf((Class) Class.forName("net.minecraft.world.entity.ai.control.MoveControl$Operation"), name);
        } catch (ClassNotFoundException e) {
            throw new net.minecraft.gametest.framework.GameTestAssertException("no MoveControl.Operation");
        }
    }

    @GameTest(template = BOX, timeoutTicks = 20)
    public static void rent_move_control_jump_ends_in_water(GameTestHelper h) {
        fill(h, Blocks.WATER, 3, 2, 3, 3, 3, 3);
        Zombie zombie = still(h, EntityType.ZOMBIE, new Vec3(3.5, 2, 3.5));
        h.runAfterDelay(2, () -> {
            check(zombie.isInWater(), "the zombie is not in water");
            MoveControl control = zombie.getMoveControl();
            RTest.set(control, MoveControl.class, "operation", vbp$operation("JUMPING"));
            zombie.setOnGround(false);
            control.tick();
            Object op = RTest.get(control, MoveControl.class, "operation");
            check(op == vbp$operation("WAIT"), "a jumping mob in water stays " + op);
            h.succeed();
        });
    }

    // ------------------------------------------------------------------ RES-ENT-N09 / AI-MNT-D5

    private static boolean advances(GameTestHelper h, Mob mob, Vec3 offset) {
        BlockPos n = h.absolutePos(new BlockPos(6, 2, 6));
        Node first = new Node(n.getX(), n.getY(), n.getZ());
        first.type = PathType.DANGER_FIRE;
        Node second = new Node(n.getX() + 4, n.getY(), n.getZ());
        second.type = PathType.DANGER_FIRE;
        Path path = new Path(List.of(first, second), n.offset(4, 0, 0), true);
        mob.moveTo(n.getX() + offset.x, n.getY() + offset.y, n.getZ() + offset.z);
        PathNavigation navigation = mob.getNavigation();
        RTest.set(navigation, PathNavigation.class, "path", path);
        RTest.invoke(navigation, PathNavigation.class, "followThePath", new Class<?>[0]);
        boolean advanced = path.getNextNodeIndex() > 0;
        navigation.stop();
        return advanced;
    }

    @GameTest(template = BOX)
    public static void rent_waypoint_arrival_at_node_centre(GameTestHelper h) {
        IronGolem golem = still(h, EntityType.IRON_GOLEM, new Vec3(12.5, 2, 12.5));
        check(!advances(h, golem, new Vec3(1.65, 0.0, 0.5)), "an iron golem 1.15 from the node centre counts as arrived (NeoForge's centred footprint)");
        check(advances(h, golem, new Vec3(0.5, 0.0, 0.5)), "an iron golem on the node centre does not arrive");
        h.succeed();
    }

    @GameTest(template = BOX)
    public static void rent_water_waypoint_vertical(GameTestHelper h) {
        Mob cod = still(h, EntityType.COD, new Vec3(12.5, 2, 12.5));
        cod.setNoGravity(true);
        check(!advances(h, cod, new Vec3(0.5, 0.7, 0.5)), "a fish 0.7 above the node arrives (native water tolerance 0.5)");
        h.succeed();
    }

    // ------------------------------------------------------------------ RES-ENT-G01 / G05 / G06

    @GameTest(template = BOX)
    public static void rent_home_bias_fractional(GameTestHelper h) {
        Cow cow = still(h, EntityType.COW, new Vec3(8.5, 2, 8.5));
        cow.restrictTo(h.absolutePos(new BlockPos(2, 2, 2)), 5);
        RTest.CountingRandom random = new RTest.CountingRandom(5L);
        RandomPos.generateRandomPosTowardDirection(cow, 10, random, new BlockPos(1, 0, 1));
        check(random.calls.equals(List.of("d", "d")), "home bias drew " + random.calls + ", not two doubles");
        RTest.CountingRandom off = new RTest.CountingRandom(5L);
        withSwitch(ParityConfig.NATIVE_HOME_BIAS, false, () -> RandomPos.generateRandomPosTowardDirection(cow, 10, off, new BlockPos(1, 0, 1)));
        check(off.calls.equals(List.of("i5", "i5")), "switch off: home bias drew " + off.calls);
        h.succeed();
    }

    @GameTest(template = BOX)
    public static void rent_flee_from_own_position(GameTestHelper h) {
        Cow cow = still(h, EntityType.COW, new Vec3(8.5, 2, 8.5));
        RTest.CountingRandom random = new RTest.CountingRandom(6L);
        RTest.setEntityRandom(cow, random);
        LandRandomPos.getPosAway(cow, 16, 7, cow.position());
        check(random.calls.size() >= 2 && random.calls.get(0).equals("d") && random.calls.get(1).equals("d"),
            "fleeing from the mob's own position did not pick a random direction first: " + random.calls);
        h.succeed();
    }

    @GameTest(template = BOX)
    public static void rent_random_pos_build_limit(GameTestHelper h) {
        Cow cow = still(h, EntityType.COW, new Vec3(8.5, 2, 8.5));
        BlockPos top = new BlockPos(0, h.getLevel().getMaxBuildHeight(), 0);
        check(GoalUtils.isOutsideLimits(top, cow), "y " + top.getY() + " (above the top block) is a valid random position");
        h.succeed();
    }

    // ------------------------------------------------------------------ RES-ENT-G02 / G03

    @GameTest(template = AIR)
    public static void rent_target_search_is_a_cube(GameTestHelper h) {
        IronGolem golem = still(h, EntityType.IRON_GOLEM, new Vec3(3.5, 2, 3.5));
        Zombie zombie = still(h, EntityType.ZOMBIE, new Vec3(3.5, 10, 3.5));
        zombie.setNoGravity(true);
        NearestAttackableTargetGoal<Zombie> goal = new NearestAttackableTargetGoal<>(golem, Zombie.class, 0, false, false, null);
        check(goal.canUse(), "an iron golem does not see a zombie 8 blocks above it");
        NearestAttackableTargetGoal<Zombie> off = new NearestAttackableTargetGoal<>(golem, Zombie.class, 0, false, false, null);
        check(!withSwitch(ParityConfig.NATIVE_TARGET_SEARCH_AREA, false, off::canUse), "switch off: the search box is not 4 blocks high");
        h.succeed();
    }

    @GameTest(template = AIR)
    public static void rent_target_range_is_live(GameTestHelper h) {
        IronGolem golem = still(h, EntityType.IRON_GOLEM, new Vec3(1.5, 2, 1.5));
        golem.setNoGravity(true);
        Zombie zombie = still(h, EntityType.ZOMBIE, new Vec3(22.5, 2, 1.5));
        zombie.setNoGravity(true);
        NearestAttackableTargetGoal<Zombie> goal = new NearestAttackableTargetGoal<>(golem, Zombie.class, 0, false, false, null);
        golem.getAttribute(Attributes.FOLLOW_RANGE).addTransientModifier(
            new AttributeModifier(ResourceLocation.fromNamespaceAndPath(VBParity.MOD_ID, "rentity_golem_range"), 20.0, AttributeModifier.Operation.ADD_VALUE));
        check(goal.canUse(), "the golem's raised follow range is not used to find a zombie 21 blocks away");
        h.succeed();
    }

    // ------------------------------------------------------------------ RES-ENT-G04

    @GameTest(template = BOX, timeoutTicks = 100)
    public static void rent_village_walk_leaves_doors_on(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos bell = h.absolutePos(new BlockPos(8, 2, 10));
        h.setBlock(8, 2, 10, Blocks.BELL);
        Zombie zombie = h.spawn(EntityType.ZOMBIE, new Vec3(8.5, 2, 6.5));
        zombie.setNoAi(true);
        zombie.setOnGround(true);
        GroundPathNavigation navigation = (GroundPathNavigation) zombie.getNavigation();
        h.runAfterDelay(2, () -> {
            level.getPoiManager().take(p -> p.is(PoiTypes.MEETING), (p, pos) -> pos.equals(bell), bell, 1);
            boolean on = vbp$doorsAfterVillageWalk(zombie, navigation);
            boolean off = withSwitch(ParityConfig.NATIVE_VILLAGE_WALK_DOORS, false, () -> vbp$doorsAfterVillageWalk(zombie, navigation));
            check(on, "the zombie's navigation was restored to 'cannot open doors' after its village walk");
            check(!off, "switch off: the zombie's navigation can open doors after its village walk");
            h.succeed();
        });
    }

    /**
     * Runs a fresh MoveThroughVillageGoal (cannot deal with doors) until it builds a path; returns the node evaluator's
     * canOpenDoors after. 1.21.1's GroundPathNavigation.canOpenDoors() returns canPassDoors (always true on ground
     * navigation), so its "restore" also leaves the flag on for every real zombie; with canPassDoors off the restore is
     * observable, which is what this checks.
     */
    private static boolean vbp$doorsAfterVillageWalk(Zombie zombie, GroundPathNavigation navigation) {
        MoveThroughVillageGoal goal = new MoveThroughVillageGoal(zombie, 1.0, false, 4, () -> false);
        navigation.setCanPassDoors(false);
        navigation.setCanOpenDoors(false);
        try {
            for (int i = 0; i < 80 && RTest.get(goal, MoveThroughVillageGoal.class, "path") == null; i++) {
                zombie.setOnGround(true);
                goal.canUse();
            }
            check(RTest.get(goal, MoveThroughVillageGoal.class, "path") != null, "the village walk built no path");
            return navigation.getNodeEvaluator().canOpenDoors();
        } finally {
            navigation.setCanPassDoors(true);
            navigation.setCanOpenDoors(false);
        }
    }

    // ------------------------------------------------------------------ RES-ENT-B01

    @GameTest(template = BOX, timeoutTicks = 20)
    public static void rent_panic_stops_path(GameTestHelper h) {
        Goat goat = still(h, EntityType.GOAT, new Vec3(2.5, 2, 2.5));
        goat.setOnGround(true);
        BlockPos target = h.absolutePos(new BlockPos(12, 2, 12));
        check(goat.getNavigation().moveTo(target.getX() + 0.5, target.getY(), target.getZ() + 0.5, 1.0), "no path");
        goat.getBrain().setMemory(MemoryModuleType.IS_PANICKING, true);
        AnimalPanic<Goat> panic = new AnimalPanic<>(2.0F);
        check(panic.tryStart(h.getLevel(), goat, h.getLevel().getGameTime()), "panic did not start");
        check(goat.getNavigation().isDone(), "a goat that starts to panic keeps its old path");
        Goat other = still(h, EntityType.GOAT, new Vec3(4.5, 2, 2.5));
        other.setOnGround(true);
        check(other.getNavigation().moveTo(target.getX() + 0.5, target.getY(), target.getZ() + 0.5, 1.0), "no path");
        other.getBrain().setMemory(MemoryModuleType.IS_PANICKING, true);
        withSwitch(ParityConfig.NATIVE_PANIC_STOPS_PATH, false, () -> new AnimalPanic<Goat>(2.0F).tryStart(h.getLevel(), other, h.getLevel().getGameTime()));
        check(!other.getNavigation().isDone(), "switch off: the vanilla goat stops its path");
        other.getNavigation().stop();
        h.succeed();
    }

    // ------------------------------------------------------------------ RES-ENT-B02

    @GameTest(template = BOX)
    public static void rent_swim_stroll_inside_restriction(GameTestHelper h) {
        fill(h, Blocks.WATER, 2, 2, 2, 13, 7, 13);
        Axolotl axolotl = still(h, EntityType.AXOLOTL, new Vec3(7.5, 4, 7.5));
        axolotl.restrictTo(axolotl.blockPosition(), 2);
        BlockPos center = axolotl.getRestrictCenter();
        for (int i = 0; i < 40; i++) {
            Vec3 pos = (Vec3) RTest.invoke(null, RandomStroll.class, "getTargetSwimPos", new Class<?>[] {PathfinderMob.class}, axolotl);
            if (pos != null) {
                check(center.distToCenterSqr(pos) < 4.0, "a restricted axolotl picked a swim target " + Math.sqrt(center.distToCenterSqr(pos)) + " from its home");
            }
        }
        h.succeed();
    }

    // ------------------------------------------------------------------ RES-ENT-B03

    @GameTest(template = BOX)
    public static void rent_temptation_memory_erased(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        Goat goat = still(h, EntityType.GOAT, new Vec3(2.5, 2, 2.5));
        FakePlayer player = FakePlayerFactory.get(level, new GameProfile(UUID.randomUUID(), "rentity-tempt"));
        FollowTemptation follow = new FollowTemptation(e -> 1.0F);
        goat.getBrain().setMemory(MemoryModuleType.IS_TEMPTED, true);
        follow.doStop(level, goat, level.getGameTime());
        check(!goat.getBrain().hasMemoryValue(MemoryModuleType.IS_TEMPTED), "IS_TEMPTED is stored after a temptation instead of erased");
        goat.getBrain().eraseMemory(MemoryModuleType.TEMPTATION_COOLDOWN_TICKS);
        goat.getBrain().setMemory(MemoryModuleType.TEMPTING_PLAYER, player);
        goat.getBrain().setMemory(MemoryModuleType.IS_TEMPTED, true);
        check(!follow.tryStart(level, goat, level.getGameTime()), "temptation starts while IS_TEMPTED is present");
        goat.getBrain().eraseMemory(MemoryModuleType.IS_TEMPTED);
        check(follow.tryStart(level, goat, level.getGameTime()), "temptation does not start while IS_TEMPTED is absent");
        follow.doStop(level, goat, level.getGameTime());
        // a 1.21.1 save holding is_tempted:false
        CompoundTag tag = new CompoundTag();
        goat.saveWithoutId(tag);
        tag.putString("id", "minecraft:goat");
        CompoundTag memories = tag.getCompound("Brain").getCompound("memories");
        CompoundTag tempted = new CompoundTag();
        tempted.putBoolean("value", false);
        memories.put("minecraft:is_tempted", tempted);
        tag.getCompound("Brain").put("memories", memories);
        tag.remove("UUID");
        Entity loaded = EntityType.loadEntityRecursive(tag, level, e -> e);
        check(loaded instanceof Goat g && !g.getBrain().hasMemoryValue(MemoryModuleType.IS_TEMPTED), "a saved is_tempted:false still blocks temptation");
        h.succeed();
    }

    // ------------------------------------------------------------------ RES-ENT-S02

    @GameTest(template = BOX)
    public static void rent_villager_refresh_keeps_saved_memories(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        Villager villager = still(h, EntityType.VILLAGER, new Vec3(3.5, 2, 3.5));
        villager.getBrain().setMemory(MemoryModuleType.HURT_BY, level.damageSources().generic());
        villager.getBrain().setMemory(MemoryModuleType.HOME, GlobalPos.of(level.dimension(), h.absolutePos(new BlockPos(1, 2, 1))));
        villager.refreshBrain(level);
        check(!villager.getBrain().hasMemoryValue(MemoryModuleType.HURT_BY), "a brain refresh kept the unsaved HURT_BY memory");
        check(villager.getBrain().hasMemoryValue(MemoryModuleType.HOME), "a brain refresh lost the saved HOME memory");
        villager.getBrain().setMemory(MemoryModuleType.HURT_BY, level.damageSources().generic());
        withSwitch(ParityConfig.NATIVE_VILLAGER_BRAIN_REFRESH, false, () -> villager.refreshBrain(level));
        check(villager.getBrain().hasMemoryValue(MemoryModuleType.HURT_BY), "switch off: the refresh drops HURT_BY");
        h.succeed();
    }

    // ------------------------------------------------------------------ RES-ENT-S04

    @GameTest(template = AIR, timeoutTicks = 60)
    public static void rent_happy_ghast_tempt_range_attribute(GameTestHelper h) {
        HappyGhast ghast = (HappyGhast) h.spawn(ModEntityTypes.HAPPY_GHAST.get(), new Vec3(1.5, 4, 12.5));
        ghast.setBaby(true);
        ghast.setNoAi(true);
        ghast.setNoGravity(true);
        ghast.getAttribute(NativeAttributes.temptRange()).setBaseValue(32.0);
        ServerPlayer player = RTest.player(h, new Vec3(22.5, 4, 12.5), 60);
        player.setNoGravity(true);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SNOWBALL));
        Sensor<? super HappyGhast> sensor = ModSensorTypes.HAPPY_GHAST_TEMPTATIONS.get().create();
        for (int i = 0; i < 25; i++) {
            sensor.tick(h.getLevel(), ghast);
        }
        boolean tempted;
        double distance;
        try {
            tempted = ghast.getBrain().getMemory(MemoryModuleType.TEMPTING_PLAYER).filter(p -> p == player).isPresent();
            distance = ghast.distanceTo(player);
        } finally {
            RTest.remove(player);
        }
        check(tempted, "a ghastling with tempt_range 32 is not tempted from " + distance + " blocks");
        h.succeed();
    }
}
