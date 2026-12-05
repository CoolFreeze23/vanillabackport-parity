package com.coolfreeze23.vbparity.fblocks;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Iterator;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.BeaconMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.ComparatorBlock;
import net.minecraft.world.level.block.DecoratedPotBlock;
import net.minecraft.world.level.block.SculkSpreader;
import net.minecraft.world.level.block.entity.ChiseledBookShelfBlockEntity;
import net.minecraft.world.level.block.entity.ComparatorBlockEntity;
import net.minecraft.world.level.block.entity.DecoratedPotBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Block details: FIN-BLOCKS-01/02/03/04/05/08 and FIN-ITEMS-02. */
@GameTestHolder("vbparity")
@PrefixGameTestTemplate(false)
public class FBlocksGameTests {
    private static final String T = "vblocks_box";
    private static final double EPS = 1.0E-9;

    // ------------------------------------------------------------------ helpers

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }

    private static <R> R withSwitch(ModConfigSpec.BooleanValue sw, boolean value, Supplier<R> body) {
        boolean previous = sw.get();
        sw.set(value);
        try {
            return body.get();
        } finally {
            sw.set(previous);
        }
    }

    private static void withSwitch(ModConfigSpec.BooleanValue sw, boolean value, Runnable body) {
        withSwitch(sw, value, () -> {
            body.run();
            return null;
        });
    }

    /** Counts nextDouble draws (Containers.dropItemStack draws three per stack, empty or not). */
    private static final class CountingRandom extends LegacyRandomSource {
        int doubles;

        CountingRandom(long seed) {
            super(seed);
        }

        @Override
        public double nextDouble() {
            this.doubles++;
            return super.nextDouble();
        }
    }

    private static <R> R withLevelRandom(Level level, RandomSource random, Supplier<R> body) {
        try {
            Field field = Level.class.getDeclaredField("random");
            field.setAccessible(true);
            Object previous = field.get(level);
            field.set(level, random);
            try {
                return body.get();
            } finally {
                field.set(level, previous);
            }
        } catch (ReflectiveOperationException e) {
            throw new GameTestAssertException("cannot swap level.random: " + e);
        }
    }

    // ------------------------------------------------------------------ FIN-BLOCKS-01 honey

    /** An armor stand against a honey block's side, not added to the world, with the given motion. */
    private static ArmorStand slider(ServerLevel level, BlockPos honey, double dx, double dy) {
        ArmorStand stand = EntityType.ARMOR_STAND.create(level);
        check(stand != null, "armor stand");
        stand.setPos(honey.getX() + 1.0 + stand.getBbWidth() / 2.0, honey.getY() + 0.2, honey.getZ() + 0.5);
        stand.setOnGround(false);
        stand.setDeltaMovement(dx, dy, 0.0);
        return stand;
    }

    private static Vec3 slide(ServerLevel level, BlockPos honey, double dx, double dy) {
        ArmorStand stand = slider(level, honey, dx, dy);
        level.getBlockState(honey).entityInside(level, honey, stand);
        return stand.getDeltaMovement();
    }

    /** FIN-BLOCKS-01: with the native inside path on, the honey slide uses the native pre-gravity conversion. */
    @GameTest(template = T)
    public static void fblocks_honey_slide_native(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos honey = h.absolutePos(new BlockPos(4, 1, 4));
        level.setBlock(honey, Blocks.HONEY_BLOCK.defaultBlockState(), Block.UPDATE_ALL);
        double slideY = (-0.05 - 0.08) * 0.98F;

        Vec3 a = withSwitch(ParityConfig.NATIVE_INSIDE_BLOCK_PATH, true, () -> slide(level, honey, 0.1, -0.2));
        check(Math.abs(a.y - slideY) < EPS, "native: post-gravity -0.2 slides to " + slideY + ", got " + a.y);
        check(Math.abs(a.x - 0.1) < EPS, "native: old dy -0.124 keeps x, got " + a.x);

        Vec3 b = withSwitch(ParityConfig.NATIVE_INSIDE_BLOCK_PATH, true, () -> slide(level, honey, 0.1, -0.3));
        double factor = -0.05 / (-0.3 / 0.98F + 0.08);
        check(Math.abs(b.x - 0.1 * factor) < EPS, "native: x factor from the pre-gravity dy, expected " + 0.1 * factor + ", got " + b.x);
        check(Math.abs(b.y - slideY) < EPS, "native: slide y " + b.y);

        Vec3 c = withSwitch(ParityConfig.NATIVE_INSIDE_BLOCK_PATH, true, () -> slide(level, honey, 0.1, -0.09));
        check(Math.abs(c.y + 0.09) < EPS, "native: post-gravity -0.09 (pre-gravity -0.012) is not sliding, got " + c.y);

        Vec3 off = withSwitch(ParityConfig.NATIVE_INSIDE_BLOCK_PATH, false, () -> slide(level, honey, 0.1, -0.2));
        check(Math.abs(off.y + 0.05) < EPS, "switch off: 1.21.1 in-move slide stores -0.05, got " + off.y);
        h.succeed();
    }

    // ------------------------------------------------------------------ FIN-BLOCKS-02 chiseled bookshelf

    private static int comparatorOutput(GameTestHelper h, BlockPos rel) {
        return h.getLevel().getBlockEntity(h.absolutePos(rel)) instanceof ComparatorBlockEntity c ? c.getOutputSignal() : -1;
    }

    /** Shelf at (3,2,2), stone at (4,2,2), comparator at (5,2,2) (floor at y 1) reading the shelf through the stone. */
    private static void bookshelfSetup(GameTestHelper h, BlockPos shelf) {
        h.setBlock(shelf.east(), Blocks.STONE);
        h.setBlock(shelf.east(2), Blocks.COMPARATOR.defaultBlockState().setValue(ComparatorBlock.FACING, Direction.WEST));
        h.setBlock(shelf, Blocks.CHISELED_BOOKSHELF);
        ChiseledBookShelfBlockEntity be = (ChiseledBookShelfBlockEntity) h.getLevel().getBlockEntity(h.absolutePos(shelf));
        check(be != null, "shelf block entity");
        be.setItem(2, new ItemStack(Items.BOOK));
        be.removeItem(2, 1);
        check(be.isEmpty() && be.getLastInteractedSlot() == 2, "empty shelf, last slot 2");
    }

    /**
     * FIN-BLOCKS-02 comparator half (no fix needed): breaking an empty shelf clears the comparator behind a solid block,
     * as natively. NeoForge's Level.removeBlockEntity already sends the update, so this guards the behaviour only.
     */
    @GameTest(template = T)
    public static void fblocks_bookshelf_comparator_cleared(GameTestHelper h) {
        BlockPos shelf = new BlockPos(3, 2, 2);
        bookshelfSetup(h, shelf);
        h.runAfterDelay(6, () -> {
            check(comparatorOutput(h, shelf.east(2)) == 3, "empty shelf with last slot 2 reads 3, got " + comparatorOutput(h, shelf.east(2)));
            h.setBlock(shelf, Blocks.AIR);
        });
        h.runAfterDelay(14, () -> {
            check(comparatorOutput(h, shelf.east(2)) == 0, "comparator cleared after the empty shelf broke, got " + comparatorOutput(h, shelf.east(2)));
            h.succeed();
        });
    }

    /** Breaks a shelf holding one book in slot 3 and returns how many doubles preceded its drop position (-1: none matched). */
    private static int bookDropOffset(ServerLevel level, BlockPos shelf) {
        level.setBlock(shelf, Blocks.CHISELED_BOOKSHELF.defaultBlockState(), Block.UPDATE_ALL);
        ((ChiseledBookShelfBlockEntity) level.getBlockEntity(shelf)).setItem(3, new ItemStack(Items.BOOK));
        long seed = 2L;
        withLevelRandom(level, new LegacyRandomSource(seed), () -> {
            level.setBlock(shelf, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            return null;
        });
        ItemEntity book = null;
        for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, new AABB(shelf).inflate(2.0))) {
            if (item.getItem().is(Items.BOOK)) {
                book = item;
            }
        }
        check(book != null, "the book dropped");
        double size = EntityType.ITEM.getWidth();
        double range = 1.0 - size;
        int found = -1;
        for (int skip = 0; skip <= 12 && found < 0; skip++) {
            RandomSource mirror = new LegacyRandomSource(seed);
            for (int k = 0; k < skip; k++) {
                mirror.nextDouble();
            }
            double x = Math.floor(shelf.getX()) + mirror.nextDouble() * range + size / 2.0;
            double y = Math.floor(shelf.getY()) + mirror.nextDouble() * range;
            double z = Math.floor(shelf.getZ()) + mirror.nextDouble() * range + size / 2.0;
            if (book.getX() == x && book.getY() == y && book.getZ() == z) {
                found = skip;
            }
        }
        book.discard();
        return found;
    }

    /** FIN-BLOCKS-02 RNG: native drops every slot through dropItemStack, three level-random doubles each (18 for 6 empty slots). */
    @GameTest(template = T)
    public static void fblocks_bookshelf_drop_draws(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos shelf = h.absolutePos(new BlockPos(8, 1, 8));
        level.setBlock(shelf, Blocks.CHISELED_BOOKSHELF.defaultBlockState(), Block.UPDATE_ALL);
        CountingRandom on = new CountingRandom(1L);
        withLevelRandom(level, on, () -> {
            level.setBlock(shelf, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            return null;
        });
        check(on.doubles == 18, "native: 18 drop draws for an empty shelf, got " + on.doubles);

        level.setBlock(shelf, Blocks.CHISELED_BOOKSHELF.defaultBlockState(), Block.UPDATE_ALL);
        CountingRandom off = new CountingRandom(1L);
        withSwitch(ParityConfig.NATIVE_RNG_ORDER, false, () -> withLevelRandom(level, off, () -> {
            level.setBlock(shelf, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            return null;
        }));
        check(off.doubles == 0, "switch off: 1.21.1 draws nothing for an empty shelf, got " + off.doubles);

        // One book in slot 3: natively its drop position comes after three empty-slot draws (doubles 10-12, not 1-3).
        check(bookDropOffset(level, shelf) == 9, "native: the book's position follows 9 empty-slot draws");
        check(withSwitch(ParityConfig.NATIVE_RNG_ORDER, false, () -> bookDropOffset(level, shelf)) == 0,
            "switch off: 1.21.1 draws the book's position first");
        h.succeed();
    }

    // ------------------------------------------------------------------ FIN-BLOCKS-03 decorated pot

    /** FIN-BLOCKS-03: pick-block on a filled pot gives the pot with its sherds, without the stored stack. */
    @GameTest(template = T)
    public static void fblocks_decorated_pot_pick(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos pos = h.absolutePos(new BlockPos(6, 1, 6));
        level.setBlock(pos, Blocks.DECORATED_POT.defaultBlockState(), Block.UPDATE_ALL);
        DecoratedPotBlockEntity pot = (DecoratedPotBlockEntity) level.getBlockEntity(pos);
        check(pot != null, "pot block entity");
        pot.setTheItem(new ItemStack(Items.DIAMOND, 64));
        BlockState state = level.getBlockState(pos);
        DecoratedPotBlock block = (DecoratedPotBlock) Blocks.DECORATED_POT;

        ItemStack pick = block.getCloneItemStack(level, pos, state);
        check(pick.is(Items.DECORATED_POT), "a decorated pot");
        check(!pick.has(DataComponents.CONTAINER), "native: no stored stack on a plain pick, got " + pick.get(DataComponents.CONTAINER));
        check(pot.getDecorations().equals(pick.get(DataComponents.POT_DECORATIONS)), "native: sherds kept");

        ItemStack off = withSwitch(ParityConfig.NATIVE_BLOCK_DETAILS, false, () -> block.getCloneItemStack(level, pos, state));
        check(off.has(DataComponents.CONTAINER), "switch off: 1.21.1 copies the stored stack");
        pot.setTheItem(ItemStack.EMPTY);
        h.succeed();
    }

    // ------------------------------------------------------------------ FIN-BLOCKS-04 sculk cursors

    private static int cursorsLeft(ServerLevel level, BlockPos origin, BlockPos near, BlockPos far) {
        SculkSpreader spreader = SculkSpreader.createLevelSpreader();
        spreader.addCursors(near, 10);
        spreader.addCursors(far, 10);
        spreader.updateCursors(level, origin, RandomSource.create(5L), true);
        int count = 0;
        for (Iterator<SculkSpreader.ChargeCursor> it = spreader.getCursors().iterator(); it.hasNext(); it.next()) {
            count++;
        }
        return count;
    }

    /**
     * FIN-BLOCKS-04: a cursor more than 1024 blocks (chessboard) from the catalyst is dropped. The catalyst position is
     * in an unloaded chunk, so neither cursor updates (no far chunk is loaded); only the range test removes one.
     */
    @GameTest(template = T)
    public static void fblocks_sculk_far_cursor(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos base = h.absolutePos(new BlockPos(2, 1, 2));
        BlockPos origin = base.offset(4000, 0, 0);
        check(!level.shouldTickBlocksAt(origin), "the catalyst position must not tick");
        BlockPos near = origin.offset(-1024, 0, 0);
        BlockPos far = origin.offset(-1025, 0, 0);
        check(cursorsLeft(level, origin, near, far) == 1, "native: the cursor 1025 blocks away is dropped, the one at 1024 kept");
        check(withSwitch(ParityConfig.NATIVE_BLOCK_DETAILS, false, () -> cursorsLeft(level, origin, near, far)) == 2,
            "switch off: 1.21.1 keeps both");
        h.succeed();
    }

    // ------------------------------------------------------------------ FIN-BLOCKS-05 section counts

    private static LevelChunkSection section(ServerLevel level) {
        return new LevelChunkSection(level.registryAccess().registryOrThrow(Registries.BIOME));
    }

    /** Lava + two water sources, recounted as on load, then the water removed: is the fluid count still positive? */
    private static boolean lavaCountedAfterWaterRemoval(ServerLevel level) {
        LevelChunkSection s = section(level);
        s.setBlockState(0, 0, 0, Blocks.LAVA.defaultBlockState());
        s.setBlockState(1, 0, 0, Blocks.WATER.defaultBlockState());
        s.setBlockState(2, 0, 0, Blocks.WATER.defaultBlockState());
        s.recalcBlockCounts();
        s.setBlockState(1, 0, 0, Blocks.AIR.defaultBlockState());
        s.setBlockState(2, 0, 0, Blocks.AIR.defaultBlockState());
        return s.isRandomlyTickingFluids();
    }

    /** A loaded stone-and-air section that then gets two water sources: does it join the random-tick pass? */
    private static boolean waterSectionRandomlyTicks(ServerLevel level) {
        LevelChunkSection s = section(level);
        s.setBlockState(0, 0, 0, Blocks.STONE.defaultBlockState());
        s.recalcBlockCounts();
        s.setBlockState(1, 0, 0, Blocks.WATER.defaultBlockState());
        s.setBlockState(2, 0, 0, Blocks.WATER.defaultBlockState());
        return s.isRandomlyTicking();
    }

    /** A loaded section holding one water source and one waterlogged slab, both removed: is it empty again? */
    private static boolean emptiedSectionHasOnlyAir(ServerLevel level) {
        LevelChunkSection s = section(level);
        s.setBlockState(0, 0, 0, Blocks.WATER.defaultBlockState());
        s.setBlockState(1, 0, 0, Blocks.OAK_SLAB.defaultBlockState().setValue(net.minecraft.world.level.block.SlabBlock.WATERLOGGED, true));
        s.recalcBlockCounts();
        s.setBlockState(0, 0, 0, Blocks.AIR.defaultBlockState());
        s.setBlockState(1, 0, 0, Blocks.AIR.defaultBlockState());
        return s.hasOnlyAir();
    }

    /**
     * FIN-BLOCKS-05: only random-ticking fluids move tickingFluidCount (water never makes a section random-tick, water
     * removals never cancel lava), and a recount counts fluids once.
     */
    @GameTest(template = T)
    public static void fblocks_section_fluid_counts(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        check(lavaCountedAfterWaterRemoval(level), "native: the lava is still counted after the water is removed");
        check(!waterSectionRandomlyTicks(level), "native: water does not make a stone section random-tick");
        check(emptiedSectionHasOnlyAir(level), "native: a section emptied of its water is only air");
        check(!withSwitch(ParityConfig.NATIVE_SECTION_FLUID_COUNTS, false, () -> lavaCountedAfterWaterRemoval(level)),
            "switch off: 1.21.1 water removals zero the lava count");
        check(withSwitch(ParityConfig.NATIVE_SECTION_FLUID_COUNTS, false, () -> waterSectionRandomlyTicks(level)),
            "switch off: 1.21.1 placed water makes the section random-tick");
        check(!withSwitch(ParityConfig.NATIVE_SECTION_FLUID_COUNTS, false, () -> emptiedSectionHasOnlyAir(level)),
            "switch off: 1.21.1 counted the fluids twice");
        h.succeed();
    }

    // ------------------------------------------------------------------ FIN-BLOCKS-08 candle offsets

    @SuppressWarnings("unchecked")
    private static Vec3 firstOffset(BlockState state) {
        try {
            Method m = CandleBlock.class.getDeclaredMethod("getParticleOffsets", BlockState.class);
            m.setAccessible(true);
            return ((Iterable<Vec3>) m.invoke(state.getBlock(), state)).iterator().next();
        } catch (ReflectiveOperationException e) {
            throw new GameTestAssertException("getParticleOffsets: " + e);
        }
    }

    /** FIN-BLOCKS-08: candle flame offsets on exact 1/16 steps. */
    @GameTest(template = T)
    public static void fblocks_candle_offsets(GameTestHelper h) {
        BlockState four = Blocks.CANDLE.defaultBlockState().setValue(CandleBlock.CANDLES, 4);
        BlockState three = Blocks.CANDLE.defaultBlockState().setValue(CandleBlock.CANDLES, 3);
        check(firstOffset(four).equals(new Vec3(7.0 / 16, 5.0 / 16, 9.0 / 16)), "native: four candles first flame (7,5,9)/16, got " + firstOffset(four));
        check(firstOffset(three).equals(new Vec3(0.5, 5.0 / 16, 10.0 / 16)), "native: three candles first flame (8,5,10)/16, got " + firstOffset(three));
        check(withSwitch(ParityConfig.NATIVE_BLOCK_DETAILS, false, () -> firstOffset(four)).equals(new Vec3(0.44, 0.313, 0.56)),
            "switch off: 1.21.1 rounded values");
        h.succeed();
    }

    // ------------------------------------------------------------------ FIN-ITEMS-02 beacon shift-click

    /** Shift-clicks a stack from main inventory slot 9 (menu slot 1) into a fresh beacon menu; returns the payment slot. */
    private static ItemStack shiftClick(GameTestHelper h, ItemStack stack) {
        Player player = h.makeMockPlayer(GameType.SURVIVAL);
        BeaconMenu menu = new BeaconMenu(0, player.getInventory());
        player.getInventory().setItem(9, stack);
        menu.quickMoveStack(player, 1);
        return menu.getSlot(0).getItem().copy();
    }

    /** FIN-ITEMS-02: a stack of payment items moves to the hotbar, a single one into the payment slot. */
    @GameTest(template = T)
    public static void fblocks_beacon_shift_click(GameTestHelper h) {
        check(shiftClick(h, new ItemStack(Items.DIAMOND, 5)).isEmpty(), "native: a stack of 5 diamonds skips the payment slot");
        ItemStack single = shiftClick(h, new ItemStack(Items.IRON_INGOT, 1));
        check(single.is(Items.IRON_INGOT) && single.getCount() == 1, "native: a single iron ingot goes into the payment slot");

        Player player = h.makeMockPlayer(GameType.SURVIVAL);
        BeaconMenu menu = new BeaconMenu(0, player.getInventory());
        player.getInventory().setItem(9, new ItemStack(Items.DIAMOND, 5));
        ItemStack moved = menu.quickMoveStack(player, 1);
        check(player.getInventory().getItem(0).getCount() == 5 && player.getInventory().getItem(9).isEmpty(),
            "native: the 5 diamonds moved to hotbar slot 0");
        check(moved.getCount() == 5, "native: returns the moved stack");

        ItemStack off = withSwitch(ParityConfig.NATIVE_BEACON_SHIFT_CLICK, false, () -> shiftClick(h, new ItemStack(Items.DIAMOND, 5)));
        check(off.getCount() == 1, "switch off: NeoForge puts one diamond into the payment slot");
        h.succeed();
    }
}
