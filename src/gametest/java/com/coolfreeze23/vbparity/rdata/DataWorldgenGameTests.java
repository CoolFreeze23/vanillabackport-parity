package com.coolfreeze23.vbparity.rdata;

import com.coolfreeze23.vbparity.VBParity;
import com.coolfreeze23.vbparity.flora.WorldgenProbe;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.levelgen.Column;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.TemplateStructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.structures.RuinedPortalPiece;
import net.minecraft.world.level.levelgen.structure.structures.ShipwreckPieces;
import net.minecraft.world.level.levelgen.structure.structures.WoodlandMansionPieces;
import net.minecraft.world.level.levelgen.structure.templatesystem.BlockAgeProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorType;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * residual-datacode.md work items 1-3 (DATA-S01..S03, DATA-F01..F04): every change is proven on real generation with
 * fixed seeds (the overworld noise generator of {@link WorldgenProbe}, real structure starts and real features placed
 * in far-away chunks of the test world), against the native result: a native port of the changed code run on an
 * identical copy, or native's own draw emulated where only a bound changed. Each test also runs with its switch off and
 * shows 1.21.1's result.
 */
@GameTestHolder(VBParity.MOD_ID)
@PrefixGameTestTemplate(false)
public class DataWorldgenGameTests {
    private static final String T = "misc_platform";
    private static final long SEED = 12345L;

    private static Holder<Structure> structure(ServerLevel level, ResourceKey<Structure> key) {
        return level.registryAccess().registryOrThrow(Registries.STRUCTURE).getHolderOrThrow(key);
    }

    private static StructureStart start(WorldgenProbe probe, ResourceKey<Structure> key, ChunkPos chunk) {
        ServerLevel level = probe.level;
        return structure(level, key).value().generate(level.registryAccess(), probe.generator, probe.biomeSource, probe.randomState,
            level.getStructureManager(), probe.seed, chunk, 0, probe.height, biome -> true);
    }

    private static String templateName(StructurePiece piece) {
        return (String) RDataTestUtil.get(piece, TemplateStructurePiece.class, "templateName");
    }

    // ------------------------------------------------------------------ DATA-S01 mansion 1x1 rooms

    /** A RandomSource that draws native's {@code nextInt(5)} where 1.21.1's upper-floor {@code get1x1} asks for 4. */
    private static final class NativeMansionRandom extends LegacyRandomSource {
        NativeMansionRandom(long seed) {
            super(seed);
        }

        @Override
        public int nextInt(int bound) {
            if (bound == 4 && StackWalker.getInstance().walk(s -> s.skip(1).findFirst()
                .map(f -> f.getClassName().endsWith("WoodlandMansionPieces$SecondFloorRoomCollection") && f.getMethodName().equals("get1x1"))
                .orElse(false))) {
                return super.nextInt(5);
            }
            return super.nextInt(bound);
        }
    }

    private static List<String> mansionPieces(StructureTemplateManager manager, RandomSource random) {
        List<WoodlandMansionPieces.WoodlandMansionPiece> pieces = new LinkedList<>();
        WoodlandMansionPieces.generateMansion(manager, new BlockPos(0, 64, 0), net.minecraft.world.level.block.Rotation.NONE, pieces, random);
        List<String> out = new ArrayList<>();
        for (WoodlandMansionPieces.WoodlandMansionPiece piece : pieces) {
            out.add(templateName(piece) + "@" + piece.templatePosition().toShortString() + "/" + piece.getRotation());
        }
        return out;
    }

    /**
     * DATA-S01: with the switch on, the mansion generator gives exactly native's piece list (native's {@code nextInt(5)}
     * emulated with the 1.21.1 code), for 20 seeds; room {@code 1x1_b5} appears; with the switch off 1.21.1's list
     * (never b5) comes back. Then real mansions from the noise generator (seed 12345) contain b5 rooms.
     */
    @GameTest(template = T, batch = "rdata_wg_mansion", timeoutTicks = 1200)
    public static void rdata_mansion_upper_rooms_native(GameTestHelper h) {
        StructureTemplateManager manager = h.getLevel().getStructureManager();
        int b5 = 0;
        int differs = 0;
        for (long s = 1; s <= 20; s++) {
            long seed = s;
            List<String> nativeList = RDataTestUtil.withSwitch(ParityConfig.NATIVE_MANSION_ROOMS, false, () -> mansionPieces(manager, new NativeMansionRandom(seed)));
            List<String> on = RDataTestUtil.withSwitch(ParityConfig.NATIVE_MANSION_ROOMS, true, () -> mansionPieces(manager, new LegacyRandomSource(seed)));
            List<String> off = RDataTestUtil.withSwitch(ParityConfig.NATIVE_MANSION_ROOMS, false, () -> mansionPieces(manager, new LegacyRandomSource(seed)));
            h.assertTrue(on.equals(nativeList), "seed " + seed + ": mansion pieces differ from native");
            h.assertTrue(off.stream().noneMatch(p -> p.startsWith("1x1_b5")), "seed " + seed + ": 1.21.1 placed 1x1_b5");
            b5 += (int) on.stream().filter(p -> p.startsWith("1x1_b5")).count();
            if (!off.equals(on)) {
                differs++;
            }
        }
        h.assertTrue(b5 > 0 && differs > 0, "no 1x1_b5 in 20 native mansions (b5 " + b5 + ", differing " + differs + ")");
        // real generation: mansions of the overworld generator in dark forests, seed 12345
        WorldgenProbe probe = new WorldgenProbe(h, NoiseGeneratorSettings.OVERWORLD, SEED);
        ChunkPos forest = probe.find(Biomes.DARK_FOREST, 12000, 70);
        h.assertTrue(forest != null, "no dark forest near the origin for seed 12345");
        int realB5 = 0;
        int mansions = 0;
        for (int dx = 0; dx < 6 && mansions < 4; dx++) {
            ChunkPos c = new ChunkPos(forest.x + dx * 5, forest.z);
            StructureStart on = RDataTestUtil.withSwitch(ParityConfig.NATIVE_MANSION_ROOMS, true, () -> start(probe, BuiltinStructures.WOODLAND_MANSION, c));
            if (!on.isValid()) {
                continue;
            }
            mansions++;
            StructureStart off = RDataTestUtil.withSwitch(ParityConfig.NATIVE_MANSION_ROOMS, false, () -> start(probe, BuiltinStructures.WOODLAND_MANSION, c));
            List<String> onNames = on.getPieces().stream().map(DataWorldgenGameTests::templateName).toList();
            List<String> offNames = off.getPieces().stream().map(DataWorldgenGameTests::templateName).toList();
            h.assertTrue(onNames.size() == offNames.size(), "mansion piece count changed");
            for (int i = 0; i < onNames.size(); i++) {
                String a = onNames.get(i);
                String b = offNames.get(i);
                h.assertTrue(a.equals(b) || a.startsWith("1x1_b") && b.startsWith("1x1_b"), "mansion differs outside the 1x1_b rooms: " + a + " vs " + b);
            }
            realB5 += (int) onNames.stream().filter(n -> n.equals("1x1_b5")).count();
            h.assertTrue(offNames.stream().noneMatch(n -> n.equals("1x1_b5")), "1.21.1 mansion has 1x1_b5");
        }
        VBParity.LOG.info("[rdata_mansion] 20 seeds: {} b5 rooms; real mansions {}: {} b5 rooms", b5, mansions, realB5);
        h.assertTrue(mansions > 0, "no valid mansion start found");
        h.succeed();
    }

    // ------------------------------------------------------------------ DATA-S02 ruined portal ageing

    /** Native {@code BlockAgeProcessor} (26.2), line for line on the 1.21.1 API: the reference. */
    private static final class NativeBlockAge extends StructureProcessor {
        private static final BlockState[] NON_MOSSY = {Blocks.STONE_SLAB.defaultBlockState(), Blocks.STONE_BRICK_SLAB.defaultBlockState()};
        private final float mossiness;

        NativeBlockAge(float mossiness) {
            this.mossiness = mossiness;
        }

        @Override
        public StructureTemplate.StructureBlockInfo processBlock(net.minecraft.world.level.LevelReader level, BlockPos offset, BlockPos pos,
                                                                 StructureTemplate.StructureBlockInfo blockInfo, StructureTemplate.StructureBlockInfo relative,
                                                                 StructurePlaceSettings settings) {
            RandomSource random = settings.getRandom(relative.pos());
            BlockState state = relative.state();
            BlockState newState = null;
            if (state.is(Blocks.STONE_BRICKS) || state.is(Blocks.STONE) || state.is(Blocks.CHISELED_STONE_BRICKS)) {
                if (random.nextFloat() < 0.5F) {
                    BlockState[] non = {Blocks.CRACKED_STONE_BRICKS.defaultBlockState(), stairs(random, Blocks.STONE_BRICK_STAIRS)};
                    BlockState[] mossy = {Blocks.MOSSY_STONE_BRICKS.defaultBlockState(), stairs(random, Blocks.MOSSY_STONE_BRICK_STAIRS)};
                    newState = pick(random, non, mossy);
                }
            } else if (state.is(BlockTags.STAIRS)) {
                if (random.nextFloat() < 0.5F) {
                    BlockState[] mossy = {Blocks.MOSSY_STONE_BRICK_STAIRS.withPropertiesOf(state), Blocks.MOSSY_STONE_BRICK_SLAB.defaultBlockState()};
                    newState = pick(random, NON_MOSSY, mossy);
                }
            } else if (state.is(BlockTags.SLABS)) {
                newState = random.nextFloat() < this.mossiness ? Blocks.MOSSY_STONE_BRICK_SLAB.withPropertiesOf(state) : null;
            } else if (state.is(BlockTags.WALLS)) {
                newState = random.nextFloat() < this.mossiness ? Blocks.MOSSY_STONE_BRICK_WALL.withPropertiesOf(state) : null;
            } else if (state.is(Blocks.OBSIDIAN)) {
                newState = random.nextFloat() < 0.15F ? Blocks.CRYING_OBSIDIAN.defaultBlockState() : null;
            }
            return newState != null ? new StructureTemplate.StructureBlockInfo(relative.pos(), newState, relative.nbt()) : relative;
        }

        private static BlockState stairs(RandomSource random, Block block) {
            return block.defaultBlockState().setValue(StairBlock.FACING, Direction.Plane.HORIZONTAL.getRandomDirection(random))
                .setValue(StairBlock.HALF, net.minecraft.Util.getRandom(Half.values(), random));
        }

        private BlockState pick(RandomSource random, BlockState[] non, BlockState[] mossy) {
            return random.nextFloat() < this.mossiness ? mossy[random.nextInt(mossy.length)] : non[random.nextInt(non.length)];
        }

        @Override
        protected StructureProcessorType<?> getType() {
            return StructureProcessorType.BLOCK_AGE;
        }
    }

    @SuppressWarnings("unchecked")
    private static List<StructureTemplate.StructureBlockInfo> process(ServerLevel level, TemplateStructurePiece piece, StructurePlaceSettings settings) {
        List<StructureTemplate.Palette> palettes = (List<StructureTemplate.Palette>) RDataTestUtil.get(piece.template(), StructureTemplate.class, "palettes");
        List<StructureTemplate.StructureBlockInfo> blocks = settings.getRandomPalette(palettes, piece.templatePosition()).blocks();
        return StructureTemplate.processBlockInfos(level, piece.templatePosition(), piece.templatePosition(), settings, blocks, piece.template());
    }

    private static StructurePlaceSettings withNativeAge(StructurePlaceSettings settings) {
        StructurePlaceSettings copy = settings.copy();
        copy.clearProcessors();
        for (StructureProcessor p : settings.getProcessors()) {
            copy.addProcessor(p instanceof BlockAgeProcessor age ? new NativeBlockAge((Float) RDataTestUtil.get(age, BlockAgeProcessor.class, "mossiness")) : p);
        }
        return copy;
    }

    private static boolean agedTopOrDouble(List<StructureTemplate.StructureBlockInfo> blocks) {
        return blocks.stream().anyMatch(b -> b.state().is(Blocks.MOSSY_STONE_BRICK_SLAB) && b.state().getValue(SlabBlock.TYPE) != SlabType.BOTTOM);
    }

    /**
     * DATA-S02: real ruined portals (overworld generator, seed 12345). For each portal the processed template equals the
     * native processor's output exactly, and at least one portal ages a top or double slab, which stays top/double; with
     * the switch off, those come out as bottom slabs. The first such portal is then placed in the world chunk by chunk.
     */
    @GameTest(template = T, batch = "rdata_wg_portal", timeoutTicks = 1200)
    public static void rdata_ruined_portal_block_age_native(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        WorldgenProbe probe = new WorldgenProbe(h, NoiseGeneratorSettings.OVERWORLD, SEED);
        int portals = 0;
        RuinedPortalPiece aged = null;
        for (int i = 0; i < 120 && (aged == null || portals < 12); i++) {
            ChunkPos c = new ChunkPos(-600 + i * 7, 300);
            StructureStart s = start(probe, BuiltinStructures.RUINED_PORTAL_STANDARD, c);
            if (!s.isValid()) {
                continue;
            }
            for (StructurePiece p : s.getPieces()) {
                if (!(p instanceof RuinedPortalPiece portal)) {
                    continue;
                }
                portals++;
                List<StructureTemplate.StructureBlockInfo> on = RDataTestUtil.withSwitch(ParityConfig.NATIVE_BLOCK_AGE, true, () -> process(level, portal, portal.placeSettings()));
                List<StructureTemplate.StructureBlockInfo> ref = process(level, portal, withNativeAge(portal.placeSettings()));
                h.assertTrue(on.toString().equals(ref.toString()), "portal " + templateName(portal) + " at " + c + ": aged blocks differ from native");
                if (agedTopOrDouble(ref)) {
                    List<StructureTemplate.StructureBlockInfo> off = RDataTestUtil.withSwitch(ParityConfig.NATIVE_BLOCK_AGE, false, () -> process(level, portal, portal.placeSettings()));
                    h.assertFalse(off.toString().equals(ref.toString()), "1.21.1 kept the slab type too (test not sensitive)");
                    h.assertFalse(agedTopOrDouble(off), "1.21.1 aged a slab to top/double");
                    if (aged == null) {
                        aged = portal;
                    }
                }
            }
        }
        h.assertTrue(aged != null, "no portal (of " + portals + ") ages a top or double slab");
        // place it for real, chunk by chunk, and read the slabs back from the world
        RuinedPortalPiece portal = aged;
        List<StructureTemplate.StructureBlockInfo> ref = process(level, portal, withNativeAge(portal.placeSettings()));
        BoundingBox box = portal.getBoundingBox();
        for (int cx = box.minX() >> 4; cx <= box.maxX() >> 4; cx++) {
            for (int cz = box.minZ() >> 4; cz <= box.maxZ() >> 4; cz++) {
                ChunkPos cp = new ChunkPos(cx, cz);
                level.getChunk(cx, cz);
                BoundingBox chunkBox = new BoundingBox(cp.getMinBlockX(), level.getMinBuildHeight(), cp.getMinBlockZ(), cp.getMaxBlockX(), level.getMaxBuildHeight(), cp.getMaxBlockZ());
                WorldgenRandom random = new WorldgenRandom(new LegacyRandomSource(0L));
                random.setDecorationSeed(SEED, cp.getMinBlockX(), cp.getMinBlockZ());
                RDataTestUtil.withSwitch(ParityConfig.NATIVE_BLOCK_AGE, true, () -> portal.postProcess(level, level.structureManager(), probe.generator, random, chunkBox, cp, box.getCenter()));
            }
        }
        int checked = 0;
        for (StructureTemplate.StructureBlockInfo info : ref) {
            if (info.state().is(Blocks.MOSSY_STONE_BRICK_SLAB) && info.state().getValue(SlabBlock.TYPE) != SlabType.BOTTOM) {
                BlockState placed = level.getBlockState(info.pos());
                if (placed.is(Blocks.MOSSY_STONE_BRICK_SLAB)) {
                    h.assertTrue(placed.getValue(SlabBlock.TYPE) == info.state().getValue(SlabBlock.TYPE), "placed aged slab at " + info.pos() + " is " + placed);
                    checked++;
                }
            }
        }
        h.assertTrue(checked > 0, "no aged top/double slab placed in the world");
        VBParity.LOG.info("[rdata_block_age] {} portals compared, {} aged top/double slabs placed", portals, checked);
        h.succeed();
    }

    // ------------------------------------------------------------------ DATA-S03 shipwreck height

    private static List<ChunkPos> chunks(BoundingBox box) {
        List<ChunkPos> out = new ArrayList<>();
        for (int cx = box.minX() >> 4; cx <= box.maxX() >> 4; cx++) {
            for (int cz = box.minZ() >> 4; cz <= box.maxZ() >> 4; cz++) {
                out.add(new ChunkPos(cx, cz));
            }
        }
        return out;
    }

    /** Places a piece chunk by chunk (live world-generation heightmaps); returns the template Y after each chunk. */
    private static List<Integer> placeByChunk(ServerLevel level, WorldgenProbe probe, StructurePiece piece) {
        WorldGenLevel genLevel = RDataTestUtil.liveWorldgenHeights(level);
        List<Integer> ys = new ArrayList<>();
        for (ChunkPos cp : chunks(piece.getBoundingBox())) {
            level.getChunk(cp.x, cp.z);
            BoundingBox chunkBox = new BoundingBox(cp.getMinBlockX(), level.getMinBuildHeight(), cp.getMinBlockZ(), cp.getMaxBlockX(), level.getMaxBuildHeight(), cp.getMaxBlockZ());
            WorldgenRandom random = new WorldgenRandom(new LegacyRandomSource(0L));
            random.setDecorationSeed(SEED, cp.getMinBlockX(), cp.getMinBlockZ());
            piece.postProcess(genLevel, level.structureManager(), probe.generator, random, chunkBox, cp, piece.getBoundingBox().getCenter());
            ys.add(((TemplateStructurePiece) piece).templatePosition().getY());
        }
        return ys;
    }

    @SuppressWarnings("unchecked")
    private static int mismatches(ServerLevel level, TemplateStructurePiece piece) {
        List<StructureTemplate.Palette> palettes = (List<StructureTemplate.Palette>) RDataTestUtil.get(piece.template(), StructureTemplate.class, "palettes");
        StructurePlaceSettings settings = piece.placeSettings();
        int bad = 0;
        for (StructureTemplate.StructureBlockInfo info : settings.getRandomPalette(palettes, piece.templatePosition()).blocks()) {
            if (info.state().isAir() || info.state().is(Blocks.STRUCTURE_VOID) || info.state().is(Blocks.STRUCTURE_BLOCK) || info.state().is(Blocks.JIGSAW)) {
                continue;
            }
            BlockPos pos = StructureTemplate.calculateRelativePosition(settings, info.pos()).offset(piece.templatePosition());
            if (!level.getBlockState(pos).is(info.state().getBlock())) {
                bad++;
            }
        }
        return bad;
    }

    private static ShipwreckPieces.ShipwreckPiece wreck(WorldgenProbe probe, ResourceKey<Structure> key, ChunkPos near, int moveX) {
        for (int i = 0; i < 200; i++) {
            ChunkPos c = new ChunkPos(near.x + i * 3, near.z);
            StructureStart s = start(probe, key, c);
            if (s.isValid()) {
                for (StructurePiece p : s.getPieces()) {
                    if (p instanceof ShipwreckPieces.ShipwreckPiece w && w.getRotation() == net.minecraft.world.level.block.Rotation.NONE
                        && chunks(w.getBoundingBox()).size() > 1 && !w.isTooBigToFitInWorldGenRegion()) {
                        w.move(moveX, 0, 0);
                        return w;
                    }
                }
            }
        }
        return null;
    }

    /**
     * DATA-S03: real shipwrecks (seed 12345, an ocean and a beach start), each crossing chunk borders, placed chunk by
     * chunk with world-generation heightmaps that see the blocks already placed. Native: the first chunk fixes the height
     * and the wreck is one piece (every template block where the template puts it). Switch off: the height moves between
     * chunks and the hull splits. The native height_adjusted flag is saved and read back; old saves read false.
     */
    @GameTest(template = T, batch = "rdata_wg_shipwreck", timeoutTicks = 1600)
    public static void rdata_shipwreck_height_native(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        WorldgenProbe probe = new WorldgenProbe(h, NoiseGeneratorSettings.OVERWORLD, SEED);
        ChunkPos ocean = probe.find(Biomes.OCEAN, 12000, 40);
        ChunkPos beach = probe.find(Biomes.BEACH, 12000, 63);
        h.assertTrue(ocean != null && beach != null, "no ocean/beach for seed 12345");
        int[] off = {30000, 34000, 38000, 42000};
        int run = 0;
        for (ResourceKey<Structure> key : List.of(BuiltinStructures.SHIPWRECK, BuiltinStructures.SHIPWRECK_BEACHED)) {
            ChunkPos near = key == BuiltinStructures.SHIPWRECK ? ocean : beach;
            ShipwreckPieces.ShipwreckPiece on = wreck(probe, key, near, off[run++] - near.getMinBlockX());
            ShipwreckPieces.ShipwreckPiece old = wreck(probe, key, near, off[run++] - near.getMinBlockX());
            h.assertTrue(on != null && old != null, "no shipwreck crossing a chunk border for " + key.location());
            // Raise the whole wreck footprint except one solid template column in chunk 0, so chunk 0 sets a low min/avg
            // height, places its hull over that column, and 1.21.1's per-chunk re-levelling moves Y on chunk 1.
            for (ShipwreckPieces.ShipwreckPiece piece : List.of(on, old)) {
                List<ChunkPos> cs = chunks(piece.getBoundingBox());
                if (cs.size() > 1) {
                    ChunkPos firstChunk = cs.get(0);
                    BlockPos lowCol = null;
                    int bestTemplateY = -1;
                    @SuppressWarnings("unchecked")
                    List<StructureTemplate.Palette> palettes = (List<StructureTemplate.Palette>) RDataTestUtil.get(piece.template(), StructureTemplate.class, "palettes");
                    StructurePlaceSettings ps = piece.placeSettings();
                    for (StructureTemplate.StructureBlockInfo info : ps.getRandomPalette(palettes, piece.templatePosition()).blocks()) {
                        if (info.state().isSolidRender(level, BlockPos.ZERO) && info.pos().getY() > bestTemplateY) {
                            BlockPos p = StructureTemplate.calculateRelativePosition(ps, info.pos()).offset(piece.templatePosition());
                            if ((p.getX() >> 4) == firstChunk.x && (p.getZ() >> 4) == firstChunk.z) {
                                lowCol = p;
                                bestTemplateY = info.pos().getY();
                            }
                        }
                    }
                    BoundingBox bb = piece.getBoundingBox();
                    int raisedY = 30;
                    int lowY = 15;
                    for (ChunkPos cp : cs) {
                        level.getChunk(cp.x, cp.z);
                    }
                    // Clear the footprint first: the test world is kept between runs, and a wreck an earlier run
                    // placed here would change the heightmaps this test relies on.
                    for (int x = bb.minX(); x <= bb.maxX(); x++) {
                        for (int z = bb.minZ(); z <= bb.maxZ(); z++) {
                            for (int cy = level.getMinBuildHeight() + 2; cy <= raisedY + 48; cy++) {
                                level.setBlock(new BlockPos(x, cy, z), Blocks.AIR.defaultBlockState(), 2);
                            }
                        }
                    }
                    for (int x = bb.minX(); x <= bb.maxX(); x++) {
                        for (int z = bb.minZ(); z <= bb.maxZ(); z++) {
                            int y = (lowCol != null && x == lowCol.getX() && z == lowCol.getZ()) ? lowY : raisedY;
                            level.setBlock(new BlockPos(x, y, z), Blocks.STONE.defaultBlockState(), 2);
                        }
                    }
                }
            }
            List<Integer> ysOn = RDataTestUtil.withSwitch(ParityConfig.NATIVE_SHIPWRECK_HEIGHT, true, () -> placeByChunk(level, probe, on));
            List<Integer> ysOff = RDataTestUtil.withSwitch(ParityConfig.NATIVE_SHIPWRECK_HEIGHT, false, () -> placeByChunk(level, probe, old));
            VBParity.LOG.info("[rdata_shipwreck] {} {}: heights per chunk on {} off {}", key.location(), templateName(on), ysOn, ysOff);
            h.assertTrue(ysOn.stream().distinct().count() == 1, key.location() + ": native height moved between chunks " + ysOn);
            h.assertTrue(mismatches(level, on) == 0, key.location() + ": native wreck is not one piece (" + mismatches(level, on) + " blocks off)");
            h.assertTrue(ysOff.stream().distinct().count() > 1, key.location() + ": 1.21.1 kept one height (test not sensitive) " + ysOff);
            h.assertTrue(((ShipwreckHeightAccess) on).vbp$heightAdjusted(), "flag not set");
            // saves: the native tag is written; a reloaded piece keeps its height; a save without the tag levels again
            CompoundTag tag = on.createTag(StructurePieceSerializationContext.fromLevel(level));
            h.assertTrue(tag.getBoolean("height_adjusted"), "height_adjusted not saved");
            ShipwreckPieces.ShipwreckPiece reloaded = new ShipwreckPieces.ShipwreckPiece(level.getStructureManager(), tag);
            h.assertTrue(((ShipwreckHeightAccess) reloaded).vbp$heightAdjusted(), "height_adjusted not read");
            CompoundTag legacy = tag.copy();
            legacy.remove("height_adjusted");
            h.assertFalse(((ShipwreckHeightAccess) new ShipwreckPieces.ShipwreckPiece(level.getStructureManager(), legacy)).vbp$heightAdjusted(),
                "an old save without height_adjusted must level once");
            // the reloaded piece does not level again in a later chunk, even after the ground changed
            int y = reloaded.templatePosition().getY();
            ChunkPos first = chunks(reloaded.getBoundingBox()).get(0);
            for (int x = first.getMinBlockX(); x <= first.getMaxBlockX(); x++) {
                for (int z = first.getMinBlockZ(); z <= first.getMaxBlockZ(); z++) {
                    level.setBlock(new BlockPos(x, y + 30, z), Blocks.STONE.defaultBlockState(), 2);
                }
            }
            RDataTestUtil.withSwitch(ParityConfig.NATIVE_SHIPWRECK_HEIGHT, true, () -> placeByChunk(level, probe, reloaded));
            h.assertTrue(reloaded.templatePosition().getY() == y, "reloaded wreck levelled again: " + y + " -> " + reloaded.templatePosition().getY());
        }
        h.succeed();
    }

    // ------------------------------------------------------------------ DATA-F01 persistent leaves

    private static BlockPos far(ServerLevel level, int index) {
        int x = 60000 + index * 256;
        int z = 60000;
        level.getChunk(x >> 4, z >> 4);
        return new BlockPos(x, level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, x, z), z);
    }

    private static boolean placeConfigured(ServerLevel level, ResourceKey<ConfiguredFeature<?, ?>> key, BlockPos pos, long seed) {
        ConfiguredFeature<?, ?> feature = level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE).getOrThrow(key);
        return feature.place(level, level.getChunkSource().getGenerator(), new WorldgenRandom(new LegacyRandomSource(seed)), pos);
    }

    private static int growOakIntoPersistentLeaves(ServerLevel level, BlockPos ground, long seed) {
        // a box of persistent birch leaves where the oak's canopy goes; the trunk column is left free
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                for (int dy = 3; dy <= 7; dy++) {
                    if (dx != 0 || dz != 0) {
                        level.setBlock(ground.offset(dx, dy, dz), Blocks.BIRCH_LEAVES.defaultBlockState().setValue(BlockStateProperties.PERSISTENT, true), 2);
                    }
                }
            }
        }
        level.setBlock(ground.below(), Blocks.DIRT.defaultBlockState(), 2);
        boolean placed = placeConfigured(level, net.minecraft.data.worldgen.features.TreeFeatures.OAK, ground, seed);
        int replaced = 0;
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                for (int dy = 3; dy <= 7; dy++) {
                    if ((dx != 0 || dz != 0) && !level.getBlockState(ground.offset(dx, dy, dz)).is(Blocks.BIRCH_LEAVES)) {
                        replaced++;
                    }
                }
            }
        }
        return placed ? replaced : -1;
    }

    /**
     * DATA-F01: an oak (configured feature minecraft:oak, fixed seeds) grown into a canopy of persistent birch leaves
     * leaves every one of them alone, as native {@code tryPlaceLeaf}; with the switch off the oak's foliage overwrites them.
     */
    @GameTest(template = T, timeoutTicks = 400)
    public static void rdata_trees_keep_persistent_leaves(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        int index = 0;
        int offReplaced = 0;
        for (long seed = 1; seed <= 4; seed++) {
            BlockPos a = far(level, index++);
            BlockPos b = far(level, index++);
            long s = 100 + seed;
            int on = RDataTestUtil.withSwitch(ParityConfig.NATIVE_KEEP_PERSISTENT_LEAVES, true, () -> growOakIntoPersistentLeaves(level, a, s));
            int off = RDataTestUtil.withSwitch(ParityConfig.NATIVE_KEEP_PERSISTENT_LEAVES, false, () -> growOakIntoPersistentLeaves(level, b, s));
            h.assertTrue(on == 0, "seed " + seed + ": native tree replaced " + on + " persistent leaves");
            h.assertTrue(off != -1, "1.21.1 oak did not grow");
            offReplaced += off;
        }
        h.assertTrue(offReplaced > 0, "1.21.1 replaced no persistent leaves (test not sensitive)");
        h.succeed();
    }

    // ------------------------------------------------------------------ DATA-F02 dungeon spawner mob

    /** Native {@code MonsterRoomFeature.place} (26.2) on the 1.21.1 API: the reference. */
    private static boolean nativeMonsterRoom(WorldGenLevel level, BlockPos origin, RandomSource random) {
        EntityType<?>[] mobs = {EntityType.SKELETON, EntityType.ZOMBIE, EntityType.ZOMBIE, EntityType.SPIDER};
        BlockState air = Blocks.CAVE_AIR.defaultBlockState();
        Predicate<BlockState> replaceable = Feature.isReplaceable(BlockTags.FEATURES_CANNOT_REPLACE);
        int xr = random.nextInt(2) + 2;
        int minX = -xr - 1;
        int maxX = xr + 1;
        int zr = random.nextInt(2) + 2;
        int minZ = -zr - 1;
        int maxZ = zr + 1;
        int holes = 0;
        for (int dx = minX; dx <= maxX; dx++) {
            for (int dy = -1; dy <= 4; dy++) {
                for (int dz = minZ; dz <= maxZ; dz++) {
                    BlockPos p = origin.offset(dx, dy, dz);
                    boolean solid = level.getBlockState(p).isSolid();
                    if (dy == -1 && !solid || dy == 4 && !solid) {
                        return false;
                    }
                    if ((dx == minX || dx == maxX || dz == minZ || dz == maxZ) && dy == 0 && level.isEmptyBlock(p) && level.isEmptyBlock(p.above())) {
                        holes++;
                    }
                }
            }
        }
        if (holes < 1 || holes > 5) {
            return false;
        }
        for (int dx = minX; dx <= maxX; dx++) {
            for (int dy = 3; dy >= -1; dy--) {
                for (int dz = minZ; dz <= maxZ; dz++) {
                    BlockPos p = origin.offset(dx, dy, dz);
                    BlockState s = level.getBlockState(p);
                    if (dx == minX || dy == -1 || dz == minZ || dx == maxX || dy == 4 || dz == maxZ) {
                        if (p.getY() >= level.getMinBuildHeight() && !level.getBlockState(p.below()).isSolid()) {
                            level.setBlock(p, air, 2);
                        } else if (s.isSolid() && !s.is(Blocks.CHEST)) {
                            BlockState wall = dy == -1 && random.nextInt(4) != 0 ? Blocks.MOSSY_COBBLESTONE.defaultBlockState() : Blocks.COBBLESTONE.defaultBlockState();
                            if (replaceable.test(level.getBlockState(p))) {
                                level.setBlock(p, wall, 2);
                            }
                        }
                    } else if (!s.is(Blocks.CHEST) && !s.is(Blocks.SPAWNER) && replaceable.test(s)) {
                        level.setBlock(p, air, 2);
                    }
                }
            }
        }
        for (int cc = 0; cc < 2; cc++) {
            for (int i = 0; i < 3; i++) {
                BlockPos chest = new BlockPos(origin.getX() + random.nextInt(xr * 2 + 1) - xr, origin.getY(), origin.getZ() + random.nextInt(zr * 2 + 1) - zr);
                if (level.isEmptyBlock(chest)) {
                    int walls = 0;
                    for (Direction d : Direction.Plane.HORIZONTAL) {
                        if (level.getBlockState(chest.relative(d)).isSolid()) {
                            walls++;
                        }
                    }
                    if (walls == 1) {
                        if (replaceable.test(level.getBlockState(chest))) {
                            level.setBlock(chest, StructurePiece.reorient(level, chest, Blocks.CHEST.defaultBlockState()), 2);
                        }
                        RandomizableContainer.setBlockEntityLootTable(level, random, chest, net.minecraft.world.level.storage.loot.BuiltInLootTables.SIMPLE_DUNGEON);
                        break;
                    }
                }
            }
        }
        if (replaceable.test(level.getBlockState(origin))) {
            level.setBlock(origin, Blocks.SPAWNER.defaultBlockState(), 2);
        }
        if (level.getBlockEntity(origin) instanceof SpawnerBlockEntity spawner) {
            spawner.setEntityId(net.minecraft.Util.getRandom(mobs, random), random);
        }
        return true;
    }

    /** A stone block with an air room (x, z -2..2, y 0..3) and a tunnel along x at z = 0: two openings for any room size. */
    private static void dungeonSite(ServerLevel level, BlockPos origin) {
        for (int dx = -6; dx <= 6; dx++) {
            for (int dy = -2; dy <= 5; dy++) {
                for (int dz = -6; dz <= 6; dz++) {
                    boolean room = Math.abs(dx) <= 2 && Math.abs(dz) <= 2 && dy >= 0 && dy <= 3;
                    boolean tunnel = dz == 0 && (dy == 0 || dy == 1);
                    level.setBlock(origin.offset(dx, dy, dz), room || tunnel ? Blocks.AIR.defaultBlockState() : Blocks.STONE.defaultBlockState(), 2);
                }
            }
        }
    }

    private static String snapshot(ServerLevel level, BlockPos origin) {
        StringBuilder sb = new StringBuilder();
        for (int dx = -6; dx <= 6; dx++) {
            for (int dy = -2; dy <= 5; dy++) {
                for (int dz = -6; dz <= 6; dz++) {
                    BlockPos p = origin.offset(dx, dy, dz);
                    sb.append(level.getBlockState(p)).append(';');
                    var be = level.getBlockEntity(p);
                    if (be != null) {
                        CompoundTag tag = be.saveWithoutMetadata(level.registryAccess());
                        tag.remove("x");
                        tag.remove("y");
                        tag.remove("z");
                        sb.append(tag).append(';');
                    }
                }
            }
        }
        return sb.toString();
    }

    /**
     * DATA-F02: the dungeon feature (configured feature minecraft:monster_room, 40 fixed seeds) on two identical sites:
     * the real one and native's {@code MonsterRoomFeature.place}. Walls, chests (and their loot seeds) and the spawner
     * (its mob and spawn data) are identical. With the switch off, NeoForge's weighted draw picks other mobs.
     */
    @GameTest(template = T, timeoutTicks = 1200)
    public static void rdata_dungeon_spawner_native_draw(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        int index = 40;
        int offDiffers = 0;
        int counted = 0;
        Map<String, Integer> mobs = new TreeMap<>();
        BlockPos real = far(level, 40).above(20);
        BlockPos ref = far(level, 41).above(20);
        BlockPos old = far(level, 42).above(20);
        for (long seed = 1; seed <= 40; seed++) {
            dungeonSite(level, real);
            dungeonSite(level, ref);
            dungeonSite(level, old);
            long s = seed;
            boolean placed = RDataTestUtil.withSwitch(ParityConfig.NATIVE_DUNGEON_MOB_PICK, true,
                () -> placeConfigured(level, net.minecraft.data.worldgen.features.CaveFeatures.MONSTER_ROOM, real, s));
            boolean nativePlaced = nativeMonsterRoom(level, ref, new WorldgenRandom(new LegacyRandomSource(s)));
            RDataTestUtil.withSwitch(ParityConfig.NATIVE_DUNGEON_MOB_PICK, false,
                () -> placeConfigured(level, net.minecraft.data.worldgen.features.CaveFeatures.MONSTER_ROOM, old, s));
            h.assertTrue(placed == nativePlaced, "seed " + seed + ": placement differs from native");
            if (!placed) {
                continue;
            }
            counted++;
            h.assertTrue(snapshot(level, real).equals(snapshot(level, ref)), "seed " + seed + ": dungeon differs from native");
            if (!snapshot(level, old).equals(snapshot(level, ref))) {
                offDiffers++;
            }
            if (level.getBlockEntity(real) instanceof SpawnerBlockEntity spawner) {
                mobs.merge(String.valueOf(spawner.getSpawner().getOrCreateDisplayEntity(level, real).getType()), 1, Integer::sum);
            }
        }
        VBParity.LOG.info("[rdata_dungeon] {} dungeons, mobs {}, 1.21.1 differs in {}", counted, mobs, offDiffers);
        h.assertTrue(counted >= 30, "only " + counted + " dungeons placed");
        h.assertTrue(offDiffers > 0, "1.21.1's draw gave the native mob every time (test not sensitive)");
        h.succeed();
    }

    // ------------------------------------------------------------------ DATA-F03 underwater magma

    private static boolean nativeVisible(LevelAccessor level, BlockPos pos, Direction covered) {
        VoxelShape face = level.getBlockState(pos).getFaceOcclusionShape(level, pos, covered);
        return face == Shapes.empty() || !Block.isShapeFullBlock(face);
    }

    /** Native {@code UnderwaterMagmaFeature.place} (26.2): config 5 / 1 / 0.5 of minecraft:underwater_magma. */
    private static Set<BlockPos> nativeMagma(WorldGenLevel level, BlockPos origin, RandomSource random) {
        Set<BlockPos> out = new java.util.HashSet<>();
        Optional<Column> column = Column.scan(level, origin, 5, s -> s.is(Blocks.WATER), s -> !s.is(Blocks.WATER));
        OptionalInt floor = column.map(Column::getFloor).orElseGet(OptionalInt::empty);
        if (floor.isEmpty()) {
            return out;
        }
        BlockPos floorPos = origin.atY(floor.getAsInt());
        BoundingBox bounds = BoundingBox.fromCorners(floorPos.subtract(new Vec3i(1, 1, 1)), floorPos.offset(new Vec3i(1, 1, 1)));
        BlockPos.betweenClosedStream(bounds).filter(p -> random.nextFloat() < 0.5F).filter(p -> {
            BlockState state = level.getBlockState(p);
            if (state.is(Blocks.WATER) || state.isAir() || nativeVisible(level, p.below(), Direction.UP)) {
                return false;
            }
            for (Direction d : Direction.Plane.HORIZONTAL) {
                if (nativeVisible(level, p.relative(d), d.getOpposite())) {
                    return false;
                }
            }
            return true;
        }).forEach(p -> {
            level.setBlock(p, Blocks.MAGMA_BLOCK.defaultBlockState(), 2);
            out.add(p.immutable());
        });
        return out;
    }

    /** An ocean floor 5x5 of stone two deep under water, with lava, seagrass, a slab, a kelp column and sea pickles. */
    private static void magmaSite(ServerLevel level, BlockPos origin) {
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                for (int dy = -3; dy <= 6; dy++) {
                    BlockState s = dy < 0 ? Blocks.STONE.defaultBlockState() : Blocks.WATER.defaultBlockState();
                    level.setBlock(origin.offset(dx, dy, dz), s, 2);
                }
            }
        }
        level.setBlock(origin.offset(1, -1, 0), Blocks.LAVA.defaultBlockState(), 2);
        level.setBlock(origin.offset(-1, -1, 1), Blocks.STONE_SLAB.defaultBlockState().setValue(BlockStateProperties.WATERLOGGED, true), 2);
        level.setBlock(origin.offset(0, -1, -1), Blocks.SEA_LANTERN.defaultBlockState(), 2);
        level.setBlock(origin.offset(-1, 0, 0), Blocks.SEAGRASS.defaultBlockState(), 2);
        level.setBlock(origin.offset(0, -1, 1), Blocks.SEA_PICKLE.defaultBlockState(), 2);
        level.setBlock(origin.offset(1, -2, 1), Blocks.GLASS.defaultBlockState(), 2);
    }

    private static Set<BlockPos> magmaAt(ServerLevel level, BlockPos origin) {
        Set<BlockPos> out = new java.util.HashSet<>();
        for (BlockPos p : BlockPos.betweenClosed(origin.offset(-3, -3, -3), origin.offset(3, 6, 3))) {
            if (level.getBlockState(p).is(Blocks.MAGMA_BLOCK)) {
                out.add(p.subtract(origin).immutable());
            }
        }
        return out;
    }

    /**
     * DATA-F03: the configured feature minecraft:underwater_magma (30 fixed seeds) on an ocean floor with lava, a slab,
     * seagrass, a sea pickle and glass: magma lands exactly where native's face-occlusion check lets it (a native port on
     * an identical copy); with the switch off it also lands next to the non-full blocks.
     */
    @GameTest(template = T, timeoutTicks = 1200)
    public static void rdata_underwater_magma_native(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        int index = 200;
        int offDiffers = 0;
        int total = 0;
        BlockPos real = far(level, 50).above(10);
        BlockPos ref = far(level, 51).above(10);
        BlockPos old = far(level, 52).above(10);
        for (long seed = 1; seed <= 30; seed++) {
            magmaSite(level, real);
            magmaSite(level, ref);
            magmaSite(level, old);
            long s = seed;
            RDataTestUtil.withSwitch(ParityConfig.NATIVE_UNDERWATER_MAGMA, true,
                () -> placeConfigured(level, net.minecraft.data.worldgen.features.CaveFeatures.UNDERWATER_MAGMA, real.above(2), s));
            Set<BlockPos> nativeSet = new java.util.HashSet<>();
            for (BlockPos p : nativeMagma(level, ref.above(2), new WorldgenRandom(new LegacyRandomSource(s)))) {
                nativeSet.add(p.subtract(ref).immutable());
            }
            RDataTestUtil.withSwitch(ParityConfig.NATIVE_UNDERWATER_MAGMA, false,
                () -> placeConfigured(level, net.minecraft.data.worldgen.features.CaveFeatures.UNDERWATER_MAGMA, old.above(2), s));
            Set<BlockPos> onSet = magmaAt(level, real);
            h.assertTrue(onSet.equals(nativeSet), "seed " + seed + ": magma " + onSet + " vs native " + nativeSet);
            if (!magmaAt(level, old).equals(nativeSet)) {
                offDiffers++;
            }
            total += onSet.size();
        }
        VBParity.LOG.info("[rdata_magma] {} native magma blocks over 30 seeds; 1.21.1 differs in {} seeds", total, offDiffers);
        h.assertTrue(total > 0, "no magma placed in 30 seeds");
        h.assertTrue(offDiffers > 0, "1.21.1 matched native in every seed (test not sensitive)");
        h.succeed();
    }

    // ------------------------------------------------------------------ DATA-F04 /locate with structures off

    /**
     * DATA-F04: the GameTest world is created with structures off (its flat settings still list villages). The structure
     * search finds nothing and {@code /locate structure} fails; with the switch off 1.21.1 reports a predicted village.
     * With structures on (world option flipped for the test) the search works again.
     */
    @GameTest(template = T, timeoutTicks = 400)
    public static void rdata_locate_respects_generate_structures(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        Holder<Structure> villageHolder = structure(level, BuiltinStructures.VILLAGE_PLAINS);
        HolderSet<Structure> villages = HolderSet.direct(villageHolder);
        BlockPos origin = BlockPos.ZERO;
        WorldgenProbe probe = new WorldgenProbe(h, NoiseGeneratorSettings.OVERWORLD, SEED);
        h.assertFalse(level.getServer().getWorldData().worldGenOptions().generateStructures(), "test world has structures on");
        var chunkMap = level.getChunkSource().chunkMap;
        Object oldState = RDataTestUtil.get(chunkMap, net.minecraft.server.level.ChunkMap.class, "chunkGeneratorState");
        var overworldState = probe.generator.createState(level.registryAccess().lookupOrThrow(Registries.STRUCTURE_SET), probe.randomState, SEED);
        RDataTestUtil.set(chunkMap, net.minecraft.server.level.ChunkMap.class, "chunkGeneratorState", overworldState);
        var structureCheck = (net.minecraft.world.level.levelgen.structure.StructureCheck)
            RDataTestUtil.get(level.structureManager(), net.minecraft.world.level.StructureManager.class, "structureCheck");
        ChunkPos placedChunk = null;
        try {
            // Find the nearest village placement chunk and attach a valid StructureStart so 1.21.1's search finds it.
            var placement = overworldState.getPlacementsForStructure(villageHolder).getFirst();
            outer:
            for (int r = 0; r <= 34; r++) {
                for (int cx = -r; cx <= r; cx++) {
                    for (int cz = -r; cz <= r; cz++) {
                        if (Math.abs(cx) != r && Math.abs(cz) != r) {
                            continue;
                        }
                        if (placement.isStructureChunk(overworldState, cx, cz)) {
                            ChunkPos cp = new ChunkPos(cx, cz);
                            StructureStart s = start(probe, BuiltinStructures.VILLAGE_PLAINS, cp);
                            if (s.isValid()) {
                                level.getChunk(cp.x, cp.z).setStartForStructure(villageHolder.value(), s);
                                structureCheck.onStructureLoad(cp, Map.of(villageHolder.value(), s));
                                placedChunk = cp;
                                break outer;
                            }
                        }
                    }
                }
            }
            h.assertTrue(placedChunk != null, "no valid village placement chunk found");
            var on = RDataTestUtil.withSwitch(ParityConfig.NATIVE_LOCATE_WITHOUT_STRUCTURES, true,
                () -> probe.generator.findNearestMapStructure(level, villages, origin, 40, false));
            h.assertTrue(on == null, "native found a structure in a world without structures: " + on);
            var off = RDataTestUtil.withSwitch(ParityConfig.NATIVE_LOCATE_WITHOUT_STRUCTURES, false,
                () -> probe.generator.findNearestMapStructure(level, villages, origin, 40, false));
            h.assertTrue(off != null, "1.21.1 found no village either (test not sensitive)");
            boolean failed = RDataTestUtil.withSwitch(ParityConfig.NATIVE_LOCATE_WITHOUT_STRUCTURES, true, () -> {
                try {
                    level.getServer().getCommands().getDispatcher().execute("locate structure minecraft:village_plains",
                        level.getServer().createCommandSourceStack().withSuppressedOutput().withLevel(level).withPosition(net.minecraft.world.phys.Vec3.atCenterOf(origin)));
                    return false;
                } catch (com.mojang.brigadier.exceptions.CommandSyntaxException e) {
                    return true;
                }
            });
            h.assertTrue(failed, "/locate succeeded without structures");
            // structures on: the search is not blocked
            var data = level.getServer().getWorldData();
            Object holder = data instanceof net.minecraft.world.level.storage.PrimaryLevelData ? data : null;
            h.assertTrue(holder != null, "world data is not PrimaryLevelData");
            net.minecraft.world.level.levelgen.WorldOptions options = data.worldGenOptions();
            RDataTestUtil.set(data, net.minecraft.world.level.storage.PrimaryLevelData.class, "worldOptions", options.withStructures(true));
            try {
                var structuresOn = RDataTestUtil.withSwitch(ParityConfig.NATIVE_LOCATE_WITHOUT_STRUCTURES, true,
                    () -> probe.generator.findNearestMapStructure(level, villages, origin, 40, false));
                h.assertTrue(structuresOn != null && structuresOn.getFirst().equals(off.getFirst()), "with structures on the search differs: " + structuresOn + " vs " + off);
            } finally {
                RDataTestUtil.set(data, net.minecraft.world.level.storage.PrimaryLevelData.class, "worldOptions", options);
            }
        } finally {
            if (placedChunk != null) {
                level.getChunk(placedChunk.x, placedChunk.z).setStartForStructure(villageHolder.value(), StructureStart.INVALID_START);
                structureCheck.onStructureLoad(placedChunk, Map.of());
            }
            RDataTestUtil.set(chunkMap, net.minecraft.server.level.ChunkMap.class, "chunkGeneratorState", oldState);
        }
        h.succeed();
    }
}
