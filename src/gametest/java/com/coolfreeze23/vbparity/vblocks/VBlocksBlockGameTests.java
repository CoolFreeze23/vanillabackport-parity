package com.coolfreeze23.vbparity.vblocks;

import static com.coolfreeze23.vbparity.vblocks.VBlocksTestUtil.T;
import static com.coolfreeze23.vbparity.vblocks.VBlocksTestUtil.check;
import static com.coolfreeze23.vbparity.vblocks.VBlocksTestUtil.withSwitch;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import java.util.List;
import java.util.OptionalInt;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.block.BambooStalkBlock;
import net.minecraft.world.level.block.BannerBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.ChiseledBookShelfBlock;
import net.minecraft.world.level.block.ComposterBlock;
import net.minecraft.world.level.block.DetectorRailBlock;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.PointedDripstoneBlock;
import net.minecraft.world.level.block.PoweredRailBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SeaPickleBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SnowyDirtBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StandingSignBlock;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.entity.ChiseledBookShelfBlockEntity;
import net.minecraft.world.level.block.entity.JukeboxBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.block.state.properties.RailShape;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Native block properties, bone-meal targets, loot, rails and other block details. */
@GameTestHolder("vbparity")
@PrefixGameTestTemplate(false)
public class VBlocksBlockGameTests {
    private static final int FLAGS_SILENT = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    /** VBLK-P01/P02: 18 blocks no longer need a tool; copper trapdoors still do. */
    @GameTest(template = T)
    public static void vblocks_no_tool_blocks(GameTestHelper h) {
        for (Block block : List.of(Blocks.STONE_PRESSURE_PLATE, Blocks.IRON_DOOR, Blocks.BREWING_STAND, Blocks.ENDER_CHEST, Blocks.BELL,
            Blocks.LANTERN, Blocks.SOUL_LANTERN, Blocks.HEAVY_WEIGHTED_PRESSURE_PLATE, Blocks.COPPER_DOOR, Blocks.WAXED_OXIDIZED_COPPER_DOOR)) {
            check(!block.defaultBlockState().requiresCorrectToolForDrops(), "native: " + block + " drops without a tool");
        }
        check(Blocks.COPPER_TRAPDOOR.defaultBlockState().requiresCorrectToolForDrops(), "copper trapdoor still needs a tool");
        check(withSwitch(ParityConfig.NATIVE_NO_TOOL_BLOCKS, false, () -> Blocks.IRON_DOOR.defaultBlockState().requiresCorrectToolForDrops()),
            "switch off: 1.21.1 iron door needs a pickaxe");
        h.succeed();
    }

    /** VBLK-P09 / P08 / P06 / P07 / P04: moving piston spawn, azalea pathing, map colours, spawner sounds. */
    @GameTest(template = T)
    public static void vblocks_block_properties(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos pos = h.absolutePos(new BlockPos(2, 2, 2));
        check(!Blocks.MOVING_PISTON.defaultBlockState().isValidSpawn(level, pos, EntityType.ZOMBIE), "native: never spawn on a moving piston");
        check(!Blocks.AZALEA.defaultBlockState().isPathfindable(PathComputationType.LAND), "native: azalea is not pathfindable");
        check(withSwitch(ParityConfig.NATIVE_AZALEA_PATHFINDING, false, () -> Blocks.AZALEA.defaultBlockState().isPathfindable(PathComputationType.LAND)),
            "switch off: 1.21.1 azalea is pathfindable");
        check(Blocks.REDSTONE_LAMP.defaultBlockState().getMapColor(level, pos) == MapColor.TERRACOTTA_ORANGE, "native: lamp is orange on maps");
        check(Blocks.WHEAT.defaultBlockState().setValue(BlockStateProperties.AGE_7, 7).getMapColor(level, pos) == MapColor.COLOR_YELLOW, "native: ripe wheat is yellow");
        check(Blocks.WHEAT.defaultBlockState().getMapColor(level, pos) == MapColor.PLANT, "young wheat stays PLANT");
        check(withSwitch(ParityConfig.NATIVE_MAP_COLORS, false, () -> Blocks.REDSTONE_LAMP.defaultBlockState().getMapColor(level, pos)) == MapColor.NONE,
            "switch off: lamp has no map colour");
        SoundType spawner = Blocks.SPAWNER.defaultBlockState().getSoundType();
        check(BuiltInRegistries.SOUND_EVENT.getKey(spawner.getBreakSound()).getPath().equals("block.spawner.break"), "native: spawner break sound");
        check(spawner.getPitch() == 1.0F, "native: spawner pitch 1.0");
        check(withSwitch(ParityConfig.NATIVE_BLOCK_SOUNDS, false, () -> Blocks.SPAWNER.defaultBlockState().getSoundType()) == SoundType.METAL,
            "switch off: METAL");
        h.succeed();
    }

    /** VBLK-G01/G02 and traces: bone meal refused where nothing can grow. */
    @GameTest(template = T)
    public static void vblocks_bonemeal_targets(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos grass = h.absolutePos(new BlockPos(2, 2, 2));
        level.setBlock(grass.below(), Blocks.DIRT.defaultBlockState(), FLAGS_SILENT);
        level.setBlock(grass, Blocks.SHORT_GRASS.defaultBlockState(), FLAGS_SILENT);
        level.setBlock(grass.above(), Blocks.STONE.defaultBlockState(), FLAGS_SILENT);
        BlockState shortGrass = level.getBlockState(grass);
        check(!((net.minecraft.world.level.block.BonemealableBlock) Blocks.SHORT_GRASS).isValidBonemealTarget(level, grass, shortGrass),
            "native: short grass under stone is not a bone-meal target");
        check(withSwitch(ParityConfig.NATIVE_BONEMEAL_TARGETS, false,
            () -> ((net.minecraft.world.level.block.BonemealableBlock) Blocks.SHORT_GRASS).isValidBonemealTarget(level, grass, shortGrass)),
            "switch off: 1.21.1 always accepts");

        BlockPos pickle = h.absolutePos(new BlockPos(5, 2, 2));
        BlockState pickleState = Blocks.SEA_PICKLE.defaultBlockState().setValue(SeaPickleBlock.WATERLOGGED, true);
        level.setBlock(pickle, pickleState, FLAGS_SILENT);
        check(!((net.minecraft.world.level.block.BonemealableBlock) Blocks.SEA_PICKLE).isValidBonemealTarget(level, pickle, pickleState),
            "native: a pickle off coral is not a target");

        BlockPos seagrass = h.absolutePos(new BlockPos(7, 2, 2));
        level.setBlock(seagrass, Blocks.SEAGRASS.defaultBlockState(), FLAGS_SILENT);
        check(!((net.minecraft.world.level.block.BonemealableBlock) Blocks.SEAGRASS).isValidBonemealTarget(level, seagrass, level.getBlockState(seagrass)),
            "native: seagrass without water above is not a target");

        BlockPos bamboo = h.absolutePos(new BlockPos(9, 2, 2));
        level.setBlock(bamboo, Blocks.BAMBOO.defaultBlockState(), FLAGS_SILENT);
        level.setBlock(bamboo.above(), Blocks.STONE.defaultBlockState(), FLAGS_SILENT);
        check(!((net.minecraft.world.level.block.BonemealableBlock) Blocks.BAMBOO).isValidBonemealTarget(level, bamboo, level.getBlockState(bamboo)),
            "native: bamboo under stone is not a target");
        h.succeed();
    }

    /** VBLK-D01: a ripe sweet berry bush drops two stacks from harvest/sweet_berry_bush. */
    @GameTest(template = T)
    public static void vblocks_sweet_berry_loot_table(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        check(level.getServer().reloadableRegistries().getLootTable(BlockInteractLoot.HARVEST_SWEET_BERRY_BUSH) != net.minecraft.world.level.storage.loot.LootTable.EMPTY,
            "harvest/sweet_berry_bush must load");
        BlockPos bush = h.absolutePos(new BlockPos(4, 2, 4));
        level.setBlock(bush.below(), Blocks.GRASS_BLOCK.defaultBlockState(), FLAGS_SILENT);
        level.setBlock(bush, Blocks.SWEET_BERRY_BUSH.defaultBlockState().setValue(SweetBerryBushBlock.AGE, 3), FLAGS_SILENT);
        Player player = h.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        level.getBlockState(bush).useWithoutItem(level, player, new BlockHitResult(Vec3.atCenterOf(bush), Direction.UP, bush, false));
        List<ItemEntity> drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(bush).inflate(2));
        check(drops.size() == 2, "native: two berry stacks, got " + drops.size());
        int count = drops.stream().mapToInt(e -> e.getItem().getCount()).sum();
        check(count >= 2 && count <= 3, "native: 2-3 berries, got " + count);
        check(level.getBlockState(bush).getValue(SweetBerryBushBlock.AGE) == 1, "bush resets to age 1");
        h.succeed();
    }

    /** VBLK-D01 switch off: one stack from level.random. */
    @GameTest(template = T)
    public static void vblocks_sweet_berry_loot_switch_off(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos bush = h.absolutePos(new BlockPos(4, 2, 4));
        level.setBlock(bush.below(), Blocks.GRASS_BLOCK.defaultBlockState(), FLAGS_SILENT);
        level.setBlock(bush, Blocks.SWEET_BERRY_BUSH.defaultBlockState().setValue(SweetBerryBushBlock.AGE, 3), FLAGS_SILENT);
        Player player = h.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        withSwitch(ParityConfig.NATIVE_BLOCK_INTERACT_LOOT, false,
            () -> level.getBlockState(bush).useWithoutItem(level, player, new BlockHitResult(Vec3.atCenterOf(bush), Direction.UP, bush, false)));
        List<ItemEntity> drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(bush).inflate(2));
        check(drops.size() == 1, "switch off: one stack, got " + drops.size());
        h.succeed();
    }

    /** VBLK-G04: grass spreading under powder snow comes out snowy. */
    @GameTest(template = T)
    public static void vblocks_snowy_spread_powder_snow(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos source = h.absolutePos(new BlockPos(6, 6, 6));
        level.setBlock(source.below(), Blocks.STONE.defaultBlockState(), FLAGS_SILENT);
        level.setBlock(source, Blocks.GRASS_BLOCK.defaultBlockState(), FLAGS_SILENT);
        BlockPos target = source.offset(-1, -3, -1);
        level.setBlock(target, Blocks.DIRT.defaultBlockState(), FLAGS_SILENT);
        level.setBlock(target.above(), Blocks.POWDER_SNOW.defaultBlockState(), FLAGS_SILENT);
        level.setBlock(source.above().east(), Blocks.GLOWSTONE.defaultBlockState(), 3); // light without depending on the time of day
        h.runAfterDelay(10, () -> {
            VBlocksTestUtil.CountingRandom random = new VBlocksTestUtil.CountingRandom().zero();
            level.getBlockState(source).randomTick(level, source, random);
            BlockState spread = level.getBlockState(target);
            check(spread.is(Blocks.GRASS_BLOCK), "setup: grass should spread to the dirt (got " + spread + ")");
            check(spread.getValue(SnowyDirtBlock.SNOWY), "native: grass under powder snow is snowy");
            h.succeed();
        });
    }

    /** Trace A-NEW-3: banners and signs default to rotation 8. */
    @GameTest(template = T)
    public static void vblocks_default_rotation(GameTestHelper h) {
        check(Blocks.WHITE_BANNER.defaultBlockState().getValue(BannerBlock.ROTATION) == 8, "native: banner default rotation 8");
        check(Blocks.OAK_SIGN.defaultBlockState().getValue(StandingSignBlock.ROTATION) == 8, "native: sign default rotation 8");
        check(Blocks.OAK_HANGING_SIGN.defaultBlockState().getValue(BlockStateProperties.ROTATION_16) == 8, "native: hanging sign default rotation 8");
        check(withSwitch(ParityConfig.NATIVE_DEFAULT_ROTATION, false, () -> Blocks.WHITE_BANNER.defaultBlockState().getValue(BannerBlock.ROTATION)) == 0,
            "switch off: 0");
        h.succeed();
    }

    /** Trace A-NEW-8: mirrored chests keep their TYPE (vanilla MC-134110, which NeoForge fixes). */
    @GameTest(template = T)
    public static void vblocks_chest_mirror_quirk(GameTestHelper h) {
        BlockState left = Blocks.CHEST.defaultBlockState().setValue(ChestBlock.TYPE, ChestType.LEFT).setValue(ChestBlock.FACING, Direction.NORTH);
        check(left.mirror(Mirror.LEFT_RIGHT).getValue(ChestBlock.TYPE) == ChestType.LEFT, "native: TYPE unchanged on mirror");
        check(withSwitch(ParityConfig.NATIVE_VANILLA_QUIRKS, false, () -> left.mirror(Mirror.LEFT_RIGHT).getValue(ChestBlock.TYPE)) == ChestType.RIGHT,
            "switch off: NeoForge swaps");
        h.succeed();
    }

    /** Trace A-NEW-10: bookshelf columns are even thirds. */
    @GameTest(template = T)
    public static void vblocks_bookshelf_slots(GameTestHelper h) {
        BlockPos pos = h.absolutePos(new BlockPos(3, 2, 3));
        BlockState shelf = Blocks.CHISELED_BOOKSHELF.defaultBlockState().setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING, Direction.SOUTH);
        // south face: x relative = hit.x - pos.x ; y = 0.75 (top row)
        BlockHitResult hit = new BlockHitResult(new Vec3(pos.getX() + 0.35, pos.getY() + 0.75, pos.getZ() + 1.0), Direction.SOUTH, pos, false);
        OptionalInt slot = (OptionalInt) VBlocksTestUtil.invoke(ChiseledBookShelfBlock.class, Blocks.CHISELED_BOOKSHELF, "getHitSlot",
            new Class<?>[] {BlockHitResult.class, BlockState.class}, hit, shelf);
        check(slot.isPresent() && slot.getAsInt() == 1, "native: x 0.35 is the middle column, got " + slot);
        OptionalInt old = withSwitch(ParityConfig.NATIVE_BOOKSHELF_SLOTS, false, () -> (OptionalInt) VBlocksTestUtil.invoke(ChiseledBookShelfBlock.class,
            Blocks.CHISELED_BOOKSHELF, "getHitSlot", new Class<?>[] {BlockHitResult.class, BlockState.class}, hit, shelf));
        check(old.isPresent() && old.getAsInt() == 0, "switch off: 1.21.1 left column, got " + old);
        h.succeed();
    }

    /** Trace A-NEW-11: a command block placed against power schedules its run. */
    @GameTest(template = T)
    public static void vblocks_command_block_placed_powered(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos pos = h.absolutePos(new BlockPos(5, 2, 5));
        level.setBlock(pos.west(), Blocks.REDSTONE_BLOCK.defaultBlockState(), FLAGS_SILENT);
        level.setBlock(pos, Blocks.COMMAND_BLOCK.defaultBlockState(), FLAGS_SILENT);
        Blocks.COMMAND_BLOCK.setPlacedBy(level, pos, level.getBlockState(pos), null, new ItemStack(Items.COMMAND_BLOCK));
        check(level.getBlockTicks().hasScheduledTick(pos, Blocks.COMMAND_BLOCK), "native: placed powered impulse block schedules a run");
        h.succeed();
    }

    /** Trace D-NEW-2: diamond ore destroyed by an explosion a player caused drops XP. */
    @GameTest(template = T)
    public static void vblocks_explosion_ore_xp(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos ore = h.absolutePos(new BlockPos(8, 2, 8));
        level.setBlock(ore, Blocks.DIAMOND_ORE.defaultBlockState(), FLAGS_SILENT);
        Player player = h.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        Explosion explosion = new Explosion(level, player, ore.getX() + 0.5, ore.getY() + 0.5, ore.getZ() + 0.5, 3.0F, false, Explosion.BlockInteraction.DESTROY);
        level.getBlockState(ore).onExplosionHit(level, ore, explosion, (stack, p) -> { });
        check(!level.getEntitiesOfClass(ExperienceOrb.class, new AABB(ore).inflate(2)).isEmpty(), "native: the ore drops XP");
        h.succeed();
    }

    /** Trace D-NEW-9: light items always carry their level. */
    @GameTest(template = T)
    public static void vblocks_light_block_item(GameTestHelper h) {
        ItemStack stack = LightBlock.setLightOnStack(new ItemStack(Items.LIGHT), 15);
        check(stack.has(DataComponents.BLOCK_STATE), "native: level 15 is stored too");
        h.succeed();
    }

    /** Trace D-NEW-8: a vine head with its own plant in front turns into body on a support update. */
    @GameTest(template = T)
    public static void vblocks_plant_head_converts(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos head = h.absolutePos(new BlockPos(4, 3, 4));
        level.setBlock(head.below(), Blocks.STONE.defaultBlockState(), FLAGS_SILENT);
        level.setBlock(head, Blocks.TWISTING_VINES.defaultBlockState(), FLAGS_SILENT);
        level.setBlock(head.above(), Blocks.TWISTING_VINES.defaultBlockState(), FLAGS_SILENT);
        BlockState updated = level.getBlockState(head).updateShape(Direction.DOWN, level.getBlockState(head.below()), level, head, head.below());
        check(updated.is(Blocks.TWISTING_VINES_PLANT), "native: head becomes plant, got " + updated);
        h.succeed();
    }

    /** Trace N-NEW-5: dripstone grows from source water held by a waterlogged block. */
    @GameTest(template = T)
    public static void vblocks_dripstone_waterlogged_source(GameTestHelper h) {
        BlockState slab = Blocks.STONE_SLAB.defaultBlockState().setValue(SlabBlock.WATERLOGGED, true);
        boolean grows = (boolean) VBlocksTestUtil.invoke(PointedDripstoneBlock.class, null, "canGrow",
            new Class<?>[] {BlockState.class, BlockState.class}, Blocks.DRIPSTONE_BLOCK.defaultBlockState(), slab);
        check(grows, "native: a waterlogged slab feeds dripstone growth");
        h.succeed();
    }

    /** Trace N-NEW-8 / M-NEW-7: powered rails relay only through powered rails; detector rails keep straight shapes on 180. */
    @GameTest(template = T)
    public static void vblocks_rails(GameTestHelper h) {
        check(Blocks.DETECTOR_RAIL.defaultBlockState().setValue(DetectorRailBlock.SHAPE, RailShape.NORTH_SOUTH).rotate(Rotation.CLOCKWISE_180)
            .getValue(DetectorRailBlock.SHAPE) == RailShape.NORTH_SOUTH, "native: NORTH_SOUTH stays on 180");
        ServerLevel level = h.getLevel();
        BlockPos a = h.absolutePos(new BlockPos(3, 2, 10));
        BlockState rail = Blocks.POWERED_RAIL.defaultBlockState().setValue(PoweredRailBlock.SHAPE, RailShape.EAST_WEST);
        level.setBlock(a.below(), Blocks.REDSTONE_BLOCK.defaultBlockState(), FLAGS_SILENT);
        // raw chunk writes: a powered rail on the redstone block, then a stale unpowered rail, then the rail that searches
        rawSet(level, a, rail.setValue(PoweredRailBlock.POWERED, true));
        rawSet(level, a.east(), rail);
        rawSet(level, a.east(2), rail);
        BlockState far = level.getBlockState(a.east(2));
        boolean found = (boolean) VBlocksTestUtil.invoke(PoweredRailBlock.class, Blocks.POWERED_RAIL, "findPoweredRailSignal",
            new Class<?>[] {net.minecraft.world.level.Level.class, BlockPos.class, BlockState.class, boolean.class, int.class}, level, a.east(2), far, true, 0);
        check(!found, "native: the unpowered rail in between stops the search");
        boolean oldFound = withSwitch(ParityConfig.NATIVE_RAILS, false, () -> (boolean) VBlocksTestUtil.invoke(PoweredRailBlock.class, Blocks.POWERED_RAIL,
            "findPoweredRailSignal", new Class<?>[] {net.minecraft.world.level.Level.class, BlockPos.class, BlockState.class, boolean.class, int.class},
            level, a.east(2), far, true, 0));
        check(oldFound, "switch off: NeoForge searches through the unpowered rail");
        h.succeed();
    }

    /** Writes a block state straight into the chunk section: no onPlace, onRemove, updates or light. */
    private static void rawSet(ServerLevel level, BlockPos pos, BlockState state) {
        net.minecraft.world.level.chunk.LevelChunk chunk = level.getChunkAt(pos);
        chunk.getSection(chunk.getSectionIndex(pos.getY())).setBlockState(pos.getX() & 15, pos.getY() & 15, pos.getZ() & 15, state);
    }

    /** Traces A-NEW-12 / E-NEW-2: composter bone meal and jukebox discs pop out at y + 1.01 exactly. */
    @GameTest(template = T)
    public static void vblocks_drop_heights(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos composter = h.absolutePos(new BlockPos(3, 2, 3));
        level.setBlock(composter, Blocks.COMPOSTER.defaultBlockState().setValue(ComposterBlock.LEVEL, 8), FLAGS_SILENT);
        ComposterBlock.extractProduce(null, level.getBlockState(composter), level, composter);
        List<ItemEntity> meal = level.getEntitiesOfClass(ItemEntity.class, new AABB(composter).inflate(1.5));
        check(meal.size() == 1 && Math.abs(meal.get(0).getY() - (composter.getY() + 1.01)) < 1.0E-6, "native: bone meal at y + 1.01");

        BlockPos jukebox = h.absolutePos(new BlockPos(9, 2, 9));
        level.setBlock(jukebox, Blocks.JUKEBOX.defaultBlockState(), 3);
        JukeboxBlockEntity be = (JukeboxBlockEntity) level.getBlockEntity(jukebox);
        be.setTheItem(new ItemStack(Items.MUSIC_DISC_CAT));
        be.popOutTheItem();
        List<ItemEntity> disc = level.getEntitiesOfClass(ItemEntity.class, new AABB(jukebox).inflate(1.5), e -> e.getItem().is(Items.MUSIC_DISC_CAT));
        check(disc.size() == 1 && Math.abs(disc.get(0).getY() - (jukebox.getY() + 1.01)) < 1.0E-6, "native: disc at y + 1.01");
        h.succeed();
    }

    /** Trace E-NEW-10: a bookshelf loaded without last_interacted_slot reads -1. */
    @GameTest(template = T)
    public static void vblocks_bookshelf_nbt_default(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos pos = h.absolutePos(new BlockPos(6, 2, 6));
        level.setBlock(pos, Blocks.CHISELED_BOOKSHELF.defaultBlockState(), 3);
        ChiseledBookShelfBlockEntity be = (ChiseledBookShelfBlockEntity) level.getBlockEntity(pos);
        be.loadWithComponents(new CompoundTag(), level.registryAccess());
        check(be.getLastInteractedSlot() == -1, "native: missing key reads -1, got " + be.getLastInteractedSlot());
        h.succeed();
    }

    /** Trace A-NEW-13 / VBLK-G03: bamboo and sweet berries draw their growth roll before the space and light checks. */
    @GameTest(template = T)
    public static void vblocks_growth_roll_order(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos bamboo = h.absolutePos(new BlockPos(2, 2, 12));
        level.setBlock(bamboo, Blocks.BAMBOO.defaultBlockState().setValue(BambooStalkBlock.STAGE, 0), FLAGS_SILENT);
        level.setBlock(bamboo.above(), Blocks.STONE.defaultBlockState(), FLAGS_SILENT);
        VBlocksTestUtil.CountingRandom random = new VBlocksTestUtil.CountingRandom();
        level.getBlockState(bamboo).randomTick(level, bamboo, random);
        check(random.ints == 1, "native: bamboo draws nextInt(3) even when blocked, drew " + random.ints);

        BlockPos bush = h.absolutePos(new BlockPos(5, 2, 12));
        level.setBlock(bush.below(), Blocks.GRASS_BLOCK.defaultBlockState(), FLAGS_SILENT);
        level.setBlock(bush, Blocks.SWEET_BERRY_BUSH.defaultBlockState(), FLAGS_SILENT);
        level.setBlock(bush.above(), Blocks.STONE.defaultBlockState(), FLAGS_SILENT);
        // the light under the stone roof must be computed before the 1.21.1 light check
        h.runAfterDelay(10, () -> {
            VBlocksTestUtil.CountingRandom berryRandom = new VBlocksTestUtil.CountingRandom();
            level.getBlockState(bush).randomTick(level, bush, berryRandom);
            check(berryRandom.ints == 1, "native: berry bush draws nextInt(5) in the dark, drew " + berryRandom.ints);
            VBlocksTestUtil.CountingRandom off = new VBlocksTestUtil.CountingRandom();
            withSwitch(ParityConfig.NATIVE_RNG_ORDER, false, () -> level.getBlockState(bush).randomTick(level, bush, off));
            check(off.ints == 0, "switch off: 1.21.1 draws nothing in the dark");
            h.succeed();
        });
    }

    /** Trace S-NEW-4: sneaking onto slime deals no fall damage. */
    @GameTest(template = T)
    public static void vblocks_slime_sneak_no_damage(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos slime = h.absolutePos(new BlockPos(4, 2, 8));
        level.setBlock(slime, Blocks.SLIME_BLOCK.defaultBlockState(), FLAGS_SILENT);
        // a sneaking zombie (no spawn invulnerability, survives the 17 damage of 1.21.1)
        net.minecraft.world.entity.monster.Zombie golem = h.spawn(EntityType.ZOMBIE, new Vec3(4.5, 3.0, 8.5));
        golem.setShiftKeyDown(true);
        float health = golem.getHealth();
        Blocks.SLIME_BLOCK.fallOn(level, level.getBlockState(slime), slime, golem, 20.0F);
        check(golem.getHealth() == health, "native: no damage when sneaking, health " + golem.getHealth());
        h.succeed();
    }

    /** Trace D-NEW-1: the dragon egg never teleports into mid-air. */
    @GameTest(template = T)
    public static void vblocks_dragon_egg_needs_support(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos egg = h.absolutePos(new BlockPos(8, 5, 8));
        level.setBlock(egg.below(), Blocks.STONE.defaultBlockState(), FLAGS_SILENT);
        level.setBlock(egg, Blocks.DRAGON_EGG.defaultBlockState(), FLAGS_SILENT);
        // every try aims one block east: x +1 (1 - 0), y 0, z 0; the target is air with air below
        VBlocksTestUtil.CountingRandom random = new VBlocksTestUtil.CountingRandom();
        for (int i = 0; i < 1000; i++) {
            random.queue(1, 0, 0, 0, 0, 0);
        }
        VBlocksTestUtil.withLevelRandom(level, random, () -> VBlocksTestUtil.invoke(net.minecraft.world.level.block.DragonEggBlock.class, Blocks.DRAGON_EGG,
            "teleport", new Class<?>[] {BlockState.class, net.minecraft.world.level.Level.class, BlockPos.class}, level.getBlockState(egg), level, egg));
        check(level.getBlockState(egg).is(Blocks.DRAGON_EGG), "native: the egg stays (no support at the target)");
        h.succeed();
    }

    /** Traces N-NEW-7 / S-NEW-3: a mob below a player who places scaffolding does not obstruct it. */
    @GameTest(template = T)
    public static void vblocks_scaffolding_not_obstructed(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos target = h.absolutePos(new BlockPos(10, 2, 10));
        h.spawn(EntityType.ZOMBIE, new Vec3(10.5, 2.0, 10.5));
        net.minecraft.server.level.ServerPlayer player = h.makeMockServerPlayerInLevel();
        player.moveTo(target.getX() + 0.5, target.getY() + 1.2, target.getZ() + 0.5);
        ItemStack stack = new ItemStack(Items.SCAFFOLDING);
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, stack);
        net.minecraft.world.item.context.BlockPlaceContext context = new net.minecraft.world.item.context.BlockPlaceContext(player,
            net.minecraft.world.InteractionHand.MAIN_HAND, stack, new BlockHitResult(Vec3.atCenterOf(target.below()).add(0.0, 0.5, 0.0), Direction.UP, target.below(), false));
        BlockState scaffolding = Blocks.SCAFFOLDING.defaultBlockState();
        boolean canPlace = (boolean) VBlocksTestUtil.invoke(net.minecraft.world.item.BlockItem.class, Items.SCAFFOLDING, "canPlace",
            new Class<?>[] {net.minecraft.world.item.context.BlockPlaceContext.class, BlockState.class}, context, scaffolding);
        check(canPlace, "native: the zombie does not obstruct scaffolding (empty-context shape empty: "
            + scaffolding.getCollisionShape(level, target, net.minecraft.world.phys.shapes.CollisionContext.empty()).isEmpty()
            + ", unobstructed: " + level.isUnobstructed(scaffolding, target, net.minecraft.world.phys.shapes.CollisionContext.empty())
            + ", clicked " + context.getClickedPos().equals(target) + ")");
        boolean old = withSwitch(ParityConfig.NATIVE_PLACEMENT_CONTEXT, false, () -> (boolean) VBlocksTestUtil.invoke(net.minecraft.world.item.BlockItem.class,
            Items.SCAFFOLDING, "canPlace", new Class<?>[] {net.minecraft.world.item.context.BlockPlaceContext.class, BlockState.class}, context, scaffolding));
        check(!old, "switch off: 1.21.1 gives scaffolding a shape for a player above, so the zombie obstructs it");
        h.succeed();
    }
}
