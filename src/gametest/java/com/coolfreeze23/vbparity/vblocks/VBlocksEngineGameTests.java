package com.coolfreeze23.vbparity.vblocks;

import static com.coolfreeze23.vbparity.vblocks.VBlocksTestUtil.T;
import static com.coolfreeze23.vbparity.vblocks.VBlocksTestUtil.check;
import static com.coolfreeze23.vbparity.vblocks.VBlocksTestUtil.withSwitch;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import java.util.ArrayList;
import java.util.List;
import java.util.Queue;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.ZombifiedPiglin;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ComparatorBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.NetherPortalBlock;
import net.minecraft.world.level.block.RedStoneWireBlock;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.level.block.TripWireBlock;
import net.minecraft.world.level.block.TripWireHookBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.ticks.LevelChunkTicks;
import net.minecraft.world.ticks.ScheduledTick;
import net.minecraft.world.ticks.TickPriority;
import net.neoforged.neoforge.gametest.GameTestHolder;
import com.coolfreeze23.vbparity.vblocks.InsidePathEntity;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Engine-level native block behaviour: random-tick range, movement path, tripwire, pistons, comparators, tick saving. */
@GameTestHolder("vbparity")
@PrefixGameTestTemplate(false)
public class VBlocksEngineGameTests {
    private static final int FLAGS_SILENT = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    private static void fillFarmland(GameTestHelper h) {
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                h.getLevel().setBlock(h.absolutePos(new BlockPos(x, 1, z)), Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, 0), FLAGS_SILENT);
            }
        }
    }

    private static int countDirt(GameTestHelper h) {
        int dirt = 0;
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                if (h.getLevel().getBlockState(h.absolutePos(new BlockPos(x, 1, z))).is(Blocks.DIRT)) {
                    dirt++;
                }
            }
        }
        return dirt;
    }

    /**
     * VBLK-F01: a forceloaded test chunk with no player near still gets random ticks natively. Dry farmland with
     * nothing above turns to dirt on its first random tick. randomTickSpeed is raised for this batch only.
     */
    @GameTest(template = T, batch = "vblocks_ticks_on", timeoutTicks = 200)
    public static void vblocks_random_ticks_without_players(GameTestHelper h) {
        GameRules.IntegerValue speed = h.getLevel().getGameRules().getRule(GameRules.RULE_RANDOMTICKING);
        int previous = speed.get();
        speed.set(60, h.getLevel().getServer());
        fillFarmland(h);
        h.onEachTick(() -> {
            if (countDirt(h) > 0) {
                speed.set(previous, h.getLevel().getServer());
                h.succeed();
            }
        });
        h.runAfterDelay(190, () -> speed.set(previous, h.getLevel().getServer()));
    }

    /** VBLK-F01 switch off: 1.21.1 random-ticks only within 128 blocks of a player, so the farmland stays. */
    @GameTest(template = T, batch = "vblocks_ticks_off", timeoutTicks = 120)
    public static void vblocks_random_ticks_switch_off(GameTestHelper h) {
        GameRules.IntegerValue speed = h.getLevel().getGameRules().getRule(GameRules.RULE_RANDOMTICKING);
        int previous = speed.get();
        boolean sw = ParityConfig.NATIVE_RANDOM_TICK_RANGE.get();
        ParityConfig.NATIVE_RANDOM_TICK_RANGE.set(false);
        speed.set(60, h.getLevel().getServer());
        fillFarmland(h);
        h.runAfterDelay(80, () -> {
            speed.set(previous, h.getLevel().getServer());
            ParityConfig.NATIVE_RANDOM_TICK_RANGE.set(sw);
            h.assertTrue(countDirt(h) == 0, "1.21.1 random-ticked a chunk with no player near");
            h.succeed();
        });
    }

    /** VBLK-F02: native portals do not spawn zombified piglins when no player is close enough for spawning. */
    @GameTest(template = T)
    public static void vblocks_portal_piglin_needs_player(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos floor = h.absolutePos(new BlockPos(8, 2, 8));
        BlockPos portal = floor.above();
        level.setBlock(floor, Blocks.OBSIDIAN.defaultBlockState(), FLAGS_SILENT);
        BlockState portalState = Blocks.NETHER_PORTAL.defaultBlockState();
        level.setBlock(portal, portalState, FLAGS_SILENT);
        GameRules.BooleanValue spawning = level.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING);
        boolean previous = spawning.get();
        AABB box = new AABB(floor).inflate(4);
        try {
            spawning.set(true, level.getServer());
            portalState.randomTick(level, portal, new VBlocksTestUtil.CountingRandom().zero());
            check(level.getEntitiesOfClass(ZombifiedPiglin.class, box).isEmpty(), "native portal spawned a piglin with no player near");
            withSwitch(ParityConfig.NATIVE_RANDOM_TICK_RANGE, false,
                () -> portalState.randomTick(level, portal, new VBlocksTestUtil.CountingRandom().zero()));
            check(!level.getEntitiesOfClass(ZombifiedPiglin.class, box).isEmpty(), "switch off: 1.21.1 should spawn the piglin");
        } finally {
            spawning.set(previous, level.getServer());
        }
        h.succeed();
    }

    /** VBLK-X01: a cow moved 3 blocks in one move through a fire block is set on fire although it ends past the fire. */
    @GameTest(template = T)
    public static void vblocks_move_path_touches_fire(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        level.setBlock(h.absolutePos(new BlockPos(3, 2, 4)), Blocks.FIRE.defaultBlockState(), FLAGS_SILENT);
        Cow cow = h.spawn(EntityType.COW, new Vec3(1.5, 2.0, 4.5));
        cow.xo = cow.getX();
        cow.yo = cow.getY();
        cow.zo = cow.getZ();
        cow.move(MoverType.SELF, new Vec3(3.0, 0.0, 0.0));
        check(cow.getRemainingFireTicks() <= 0, "native: move() itself applies nothing; the tick applies the path");
        ((InsidePathEntity) cow).vbp$applyEffectsFromBlocks();
        check(cow.getX() - h.absolutePos(BlockPos.ZERO).getX() > 4.0, "cow did not move past the fire: " + cow.getX());
        check(cow.getRemainingFireTicks() > 0, "native: the cow passed through fire and should burn");

        Cow other = h.spawn(EntityType.COW, new Vec3(1.5, 2.0, 6.5));
        level.setBlock(h.absolutePos(new BlockPos(3, 2, 6)), Blocks.FIRE.defaultBlockState(), FLAGS_SILENT);
        withSwitch(ParityConfig.NATIVE_INSIDE_BLOCK_PATH, false, () -> other.move(MoverType.SELF, new Vec3(3.0, 0.0, 0.0)));
        check(other.getRemainingFireTicks() <= 0, "switch off: 1.21.1 only checks the end box");
        h.succeed();
    }

    /** VBLK-R02: the entity that touched the wire presses it even if its box is elsewhere; release re-arms after one tick. */
    @GameTest(template = T)
    public static void vblocks_tripwire_native_press(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos wire = h.absolutePos(new BlockPos(4, 2, 4));
        level.setBlock(wire, Blocks.TRIPWIRE.defaultBlockState(), FLAGS_SILENT);
        ItemEntity far = h.spawn(EntityType.ITEM, new Vec3(10.5, 2.0, 10.5));
        level.getBlockState(wire).entityInside(level, wire, far);
        check(level.getBlockState(wire).getValue(TripWireBlock.POWERED), "native: the touching entity presses the wire");

        BlockPos wire2 = h.absolutePos(new BlockPos(6, 2, 4));
        level.setBlock(wire2, Blocks.TRIPWIRE.defaultBlockState(), FLAGS_SILENT);
        withSwitch(ParityConfig.NATIVE_TRIPWIRE, false, () -> level.getBlockState(wire2).entityInside(level, wire2, far));
        check(!level.getBlockState(wire2).getValue(TripWireBlock.POWERED), "switch off: 1.21.1 re-queries the wire box");

        // release: powered wire with nobody on it, tick -> unpowered and a pending 0-tick recheck blocks re-pressing
        BlockPos wire3 = h.absolutePos(new BlockPos(8, 2, 4));
        level.setBlock(wire3, Blocks.TRIPWIRE.defaultBlockState().setValue(TripWireBlock.POWERED, true), FLAGS_SILENT);
        level.getBlockState(wire3).tick(level, wire3, level.random);
        check(!level.getBlockState(wire3).getValue(TripWireBlock.POWERED), "tick should release the wire");
        check(level.getBlockTicks().hasScheduledTick(wire3, Blocks.TRIPWIRE), "native: release schedules a recheck");
        ItemEntity on = h.spawn(EntityType.ITEM, new Vec3(8.5, 2.05, 4.5));
        level.getBlockState(wire3).entityInside(level, wire3, on);
        check(!level.getBlockState(wire3).getValue(TripWireBlock.POWERED), "native: a pending tick keeps the wire from re-pressing");
        h.succeed();
    }

    /** Trace S-NEW-5: breaking one of two connected hooks detaches nothing natively; 1.21.1 un-attaches the string. */
    @GameTest(template = T)
    public static void vblocks_tripwire_hook_removal(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos support0 = h.absolutePos(new BlockPos(2, 2, 8));
        for (int x = 2; x <= 7; x++) {
            level.setBlock(h.absolutePos(new BlockPos(x, 1, 8)), Blocks.STONE.defaultBlockState(), FLAGS_SILENT);
        }
        BlockPos hookA = h.absolutePos(new BlockPos(3, 3, 8));
        BlockPos hookB = h.absolutePos(new BlockPos(6, 3, 8));
        level.setBlock(hookA.below(), Blocks.STONE.defaultBlockState(), FLAGS_SILENT);
        // hooks hang on a wall block behind them
        level.setBlock(hookA.west(), Blocks.STONE.defaultBlockState(), FLAGS_SILENT);
        level.setBlock(hookB.east(), Blocks.STONE.defaultBlockState(), FLAGS_SILENT);
        level.setBlock(hookA, Blocks.TRIPWIRE_HOOK.defaultBlockState().setValue(TripWireHookBlock.FACING, Direction.EAST), FLAGS_SILENT);
        level.setBlock(hookB, Blocks.TRIPWIRE_HOOK.defaultBlockState().setValue(TripWireHookBlock.FACING, Direction.WEST), FLAGS_SILENT);
        level.setBlock(hookA.east(), Blocks.TRIPWIRE.defaultBlockState(), FLAGS_SILENT);
        level.setBlock(hookA.east(2), Blocks.TRIPWIRE.defaultBlockState(), FLAGS_SILENT);
        TripWireHookBlock.calculateState(level, hookA, level.getBlockState(hookA), false, false, -1, null);
        check(level.getBlockState(hookA.east()).getValue(TripWireBlock.ATTACHED), "setup: string should be attached");
        level.destroyBlock(hookA, false);
        check(level.getBlockState(hookA.east()).getValue(TripWireBlock.ATTACHED), "native: the source hook is gone, so the string keeps ATTACHED");
        h.succeed();
    }

    /**
     * VBLK-R01: a piston destroys a powered wire in front of a lit lamp it pushes. Natively the wire's removal updates
     * run after the lamp became a moving piston, so no lamp tick is scheduled at the lamp's old position.
     */
    @GameTest(template = T)
    public static void vblocks_piston_destroy_updates_after_move(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos piston = h.absolutePos(new BlockPos(3, 2, 5));
        BlockPos lamp = piston.east();
        BlockPos wire = lamp.east();
        level.setBlock(piston.west(), Blocks.REDSTONE_BLOCK.defaultBlockState(), FLAGS_SILENT);
        BlockState pistonState = Blocks.PISTON.defaultBlockState().setValue(PistonBaseBlock.FACING, Direction.EAST);
        level.setBlock(piston, pistonState, FLAGS_SILENT);
        // wire first (its onPlace recomputes power and updates around it), then power it without updates, then the lamp
        level.setBlock(wire, Blocks.REDSTONE_WIRE.defaultBlockState(), FLAGS_SILENT);
        level.setBlock(wire, Blocks.REDSTONE_WIRE.defaultBlockState().setValue(RedStoneWireBlock.POWER, 15), FLAGS_SILENT);
        level.setBlock(lamp, Blocks.REDSTONE_LAMP.defaultBlockState().setValue(RedstoneLampBlock.LIT, true), FLAGS_SILENT);
        check(!level.getBlockTicks().hasScheduledTick(lamp, Blocks.REDSTONE_LAMP), "setup: no lamp tick yet");
        pistonState.triggerEvent(level, piston, 0, Direction.EAST.get3DDataValue());
        check(level.getBlockState(lamp).is(Blocks.MOVING_PISTON), "setup: the lamp should be moving");
        check(!level.getBlockTicks().hasScheduledTick(lamp, Blocks.REDSTONE_LAMP), "native: the wire's removal updates ran before the lamp moved");
        h.succeed();
    }

    /** VBLK-R01 switch off: 1.21.1 sends the wire's removal updates first, so the lamp schedules its off tick. */
    @GameTest(template = T)
    public static void vblocks_piston_destroy_switch_off(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos piston = h.absolutePos(new BlockPos(3, 2, 5));
        BlockPos lamp = piston.east();
        BlockPos wire = lamp.east();
        level.setBlock(piston.west(), Blocks.REDSTONE_BLOCK.defaultBlockState(), FLAGS_SILENT);
        BlockState pistonState = Blocks.PISTON.defaultBlockState().setValue(PistonBaseBlock.FACING, Direction.EAST);
        level.setBlock(piston, pistonState, FLAGS_SILENT);
        // wire first (its onPlace recomputes power and updates around it), then power it without updates, then the lamp
        level.setBlock(wire, Blocks.REDSTONE_WIRE.defaultBlockState(), FLAGS_SILENT);
        level.setBlock(wire, Blocks.REDSTONE_WIRE.defaultBlockState().setValue(RedStoneWireBlock.POWER, 15), FLAGS_SILENT);
        level.setBlock(lamp, Blocks.REDSTONE_LAMP.defaultBlockState().setValue(RedstoneLampBlock.LIT, true), FLAGS_SILENT);
        check(!level.getBlockTicks().hasScheduledTick(lamp, Blocks.REDSTONE_LAMP), "setup: no lamp tick yet");
        withSwitch(ParityConfig.NATIVE_PISTON_DESTROY_ORDER, false, () -> pistonState.triggerEvent(level, piston, 0, Direction.EAST.get3DDataValue()));
        check(level.getBlockTicks().hasScheduledTick(lamp, Blocks.REDSTONE_LAMP), "switch off: 1.21.1 should update the lamp before it moves");
        h.succeed();
    }

    @SuppressWarnings("unchecked")
    private static long subTick(ServerLevel level, BlockPos pos, Block block) {
        LevelChunkTicks<Block> ticks = (LevelChunkTicks<Block>) level.getChunkAt(pos).getBlockTicks();
        Queue<ScheduledTick<Block>> queue = (Queue<ScheduledTick<Block>>) VBlocksTestUtil.field(LevelChunkTicks.class, ticks, "tickQueue");
        for (ScheduledTick<Block> tick : queue) {
            if (tick.pos().equals(pos) && tick.type() == block) {
                return tick.subTickOrder();
            }
        }
        return -1;
    }

    /** VBLK-R03: native updates the comparators around a container in N, E, S, W order, so the east one ticks first. */
    @GameTest(template = T)
    public static void vblocks_comparator_update_order(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos chest = h.absolutePos(new BlockPos(8, 2, 8));
        level.setBlock(chest, Blocks.CHEST.defaultBlockState(), 3);
        BlockPos east = chest.east();
        BlockPos west = chest.west();
        level.setBlock(east, Blocks.COMPARATOR.defaultBlockState().setValue(ComparatorBlock.FACING, Direction.WEST), FLAGS_SILENT);
        level.setBlock(west, Blocks.COMPARATOR.defaultBlockState().setValue(ComparatorBlock.FACING, Direction.EAST), FLAGS_SILENT);
        ((ChestBlockEntity) level.getBlockEntity(chest)).setItem(0, new ItemStack(Items.STONE, 64));
        long e = subTick(level, east, Blocks.COMPARATOR);
        long w = subTick(level, west, Blocks.COMPARATOR);
        check(e >= 0 && w >= 0, "both comparators should schedule a tick: " + e + " " + w);
        check(e < w, "native: east before west (" + e + " / " + w + ")");

        BlockPos chest2 = h.absolutePos(new BlockPos(8, 2, 12));
        level.setBlock(chest2, Blocks.CHEST.defaultBlockState(), 3);
        level.setBlock(chest2.east(), Blocks.COMPARATOR.defaultBlockState().setValue(ComparatorBlock.FACING, Direction.WEST), FLAGS_SILENT);
        level.setBlock(chest2.west(), Blocks.COMPARATOR.defaultBlockState().setValue(ComparatorBlock.FACING, Direction.EAST), FLAGS_SILENT);
        withSwitch(ParityConfig.NATIVE_COMPARATOR_UPDATE_ORDER, false,
            () -> ((ChestBlockEntity) level.getBlockEntity(chest2)).setItem(0, new ItemStack(Items.STONE, 64)));
        long e2 = subTick(level, chest2.east(), Blocks.COMPARATOR);
        long w2 = subTick(level, chest2.west(), Blocks.COMPARATOR);
        check(w2 < e2, "switch off: NeoForge order west before east (" + e2 + " / " + w2 + ")");
        h.succeed();
    }

    /** Trace S-NEW-5: scheduled ticks are saved in sub-tick order. */
    @GameTest(template = T)
    public static void vblocks_chunk_ticks_saved_in_order(GameTestHelper h) {
        LevelChunkTicks<Block> ticks = new LevelChunkTicks<>();
        for (int i = 5; i >= 1; i--) {
            ticks.schedule(new ScheduledTick<>(Blocks.STONE, new BlockPos(i, 0, 0), 100L, TickPriority.NORMAL, i));
        }
        ListTag saved = ticks.save(90L, block -> "minecraft:stone");
        List<Integer> xs = new ArrayList<>();
        for (int i = 0; i < saved.size(); i++) {
            xs.add(((CompoundTag) saved.get(i)).getInt("x"));
        }
        check(xs.equals(List.of(1, 2, 3, 4, 5)), "native: saved in sub-tick order, got " + xs);
        h.succeed();
    }

    /** Trace S-NEW-3: a sponge placed into water with an item is already wet when the placement finishes reading it. */
    @GameTest(template = T)
    public static void vblocks_place_order_runs_on_place_at_once(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        boolean[] seenWet = new boolean[1];
        BlockPos pos = h.absolutePos(new BlockPos(5, 3, 5));
        level.setBlock(pos.east(), Blocks.WATER.defaultBlockState(), 3);
        level.captureBlockSnapshots = true;
        try {
            level.setBlock(pos, Blocks.SPONGE.defaultBlockState(), 3);
            seenWet[0] = level.getBlockState(pos).is(Blocks.WET_SPONGE);
        } finally {
            level.captureBlockSnapshots = false;
            level.capturedBlockSnapshots.clear();
        }
        check(seenWet[0], "native: onPlace runs during placement (sponge absorbs at once)");
        h.succeed();
    }

    /** VBLK-F02: the vanilla portal spawn predicate also refuses Peaceful before drawing. */
    @GameTest(template = T)
    public static void vblocks_portal_no_roll_on_peaceful(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos portal = h.absolutePos(new BlockPos(8, 3, 8));
        level.setBlock(portal.below(), Blocks.OBSIDIAN.defaultBlockState(), FLAGS_SILENT);
        level.setBlock(portal, Blocks.NETHER_PORTAL.defaultBlockState(), FLAGS_SILENT);
        GameRules.BooleanValue spawning = level.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING);
        boolean previous = spawning.get();
        net.minecraft.world.Difficulty difficulty = level.getDifficulty();
        VBlocksTestUtil.CountingRandom random = new VBlocksTestUtil.CountingRandom().zero();
        try {
            spawning.set(true, level.getServer());
            level.getServer().setDifficulty(net.minecraft.world.Difficulty.PEACEFUL, true);
            level.getBlockState(portal).randomTick(level, portal, random);
        } finally {
            level.getServer().setDifficulty(difficulty, true);
            spawning.set(previous, level.getServer());
        }
        check(random.ints == 0, "native: no nextInt(2000) on Peaceful, drew " + random.ints);
        h.succeed();
    }

    /**
     * VBLK-X01: native applies a step's effects in type order: a cow standing in fire and water at once is ignited, hurt
     * by the fire, then extinguished by the water, all in the same application.
     */
    @GameTest(template = T)
    public static void vblocks_inside_effect_order(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos fire = h.absolutePos(new BlockPos(4, 2, 4));
        level.setBlock(fire, Blocks.FIRE.defaultBlockState(), FLAGS_SILENT);
        level.setBlock(fire.east(), Blocks.WATER.defaultBlockState(), FLAGS_SILENT);
        Cow cow = h.spawn(EntityType.COW, new Vec3(5.0, 2.0, 4.5));
        float health = cow.getHealth();
        Vec3 pos = cow.position();
        ((InsidePathEntity) cow).vbp$applyEffectsFromBlocks(pos, pos);
        check(cow.getHealth() < health, "native: the fire hurt the cow");
        check(!cow.isOnFire(), "native: EXTINGUISH runs after FIRE_IGNITE in the same step, ticks " + cow.getRemainingFireTicks());
        h.succeed();
    }
}
