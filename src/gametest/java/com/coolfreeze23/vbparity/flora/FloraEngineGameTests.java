package com.coolfreeze23.vbparity.flora;

import com.coolfreeze23.vbparity.VBParity;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Engine round: TBLK-203 huge mushroom placement, TBLK-202 trees through small flowers, TBLK-352 sapling bone meal. */
@GameTestHolder(VBParity.MOD_ID)
@PrefixGameTestTemplate(false)
public class FloraEngineGameTests {
    private static final String T = "flora_empty";

    private static ConfiguredFeature<?, ?> feature(GameTestHelper h, String id) {
        ConfiguredFeature<?, ?> f = h.getLevel().registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE).get(ResourceLocation.withDefaultNamespace(id));
        h.assertTrue(f != null, "missing configured feature " + id);
        return f;
    }

    private static void clearAbove(GameTestHelper h, int y) {
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                for (int yy = y; yy < 10; yy++) {
                    h.setBlock(new BlockPos(x, yy, z), Blocks.AIR);
                }
            }
        }
    }

    private static boolean place(GameTestHelper h, ConfiguredFeature<?, ?> f, BlockPos rel, long seed) {
        ServerLevel level = h.getLevel();
        return f.place(level, level.getChunkSource().getGenerator(), RandomSource.create(seed), h.absolutePos(rel));
    }

    private static void withSwitch(ModConfigSpec.BooleanValue sw, boolean value, Runnable body) {
        boolean before = sw.get();
        sw.set(value);
        try {
            body.run();
        } finally {
            sw.set(before);
        }
    }

    /**
     * Glass panes (not air, not #replaceable_by_mushrooms, not solid-render) along a red cap's side wall. The red mushroom's
     * position check only looks at the centre column, so the cap reaches them: natively they stay, 1.21.1 overwrites them.
     */
    @GameTest(template = T)
    public static void flora_e_huge_mushroom_keeps_unreplaceable(GameTestHelper h) {
        ConfiguredFeature<?, ?> mushroom = feature(h, "huge_red_mushroom");
        BlockPos origin = new BlockPos(8, 1, 8);
        h.setBlock(origin.below(), Blocks.MYCELIUM);
        for (int y = 1; y <= 8; y++) {
            h.setBlock(origin.offset(2, y, 0), Blocks.GLASS_PANE);
        }
        h.assertTrue(place(h, mushroom, origin, 7L), "mushroom did not grow");
        h.assertBlockPresent(Blocks.MUSHROOM_STEM, origin);
        int replaced = 0;
        for (int y = 1; y <= 8; y++) {
            replaced += h.getBlockState(origin.offset(2, y, 0)).is(Blocks.RED_MUSHROOM_BLOCK) ? 1 : 0;
        }
        h.assertTrue(replaced == 0, replaced + " glass panes overwritten by the cap");

        clearAbove(h, 1);
        h.setBlock(origin.below(), Blocks.MYCELIUM);
        for (int y = 1; y <= 8; y++) {
            h.setBlock(origin.offset(2, y, 0), Blocks.GLASS_PANE);
        }
        withSwitch(ParityConfig.NATIVE_HUGE_MUSHROOMS, false, () -> place(h, mushroom, origin, 7L));
        int legacy = 0;
        for (int y = 1; y <= 8; y++) {
            legacy += h.getBlockState(origin.offset(2, y, 0)).is(Blocks.RED_MUSHROOM_BLOCK) ? 1 : 0;
        }
        h.assertTrue(legacy > 0, "switch off: 1.21.1 cap should overwrite the panes");
        h.succeed();
    }

    /** A poppy where the trunk goes: native trees replace it (#small_flowers); 1.21.1 refuses to grow. */
    @GameTest(template = T)
    public static void flora_e_tree_replaces_small_flower(GameTestHelper h) {
        ConfiguredFeature<?, ?> oak = feature(h, "oak");
        BlockPos origin = new BlockPos(8, 2, 8);
        h.setBlock(origin.below(), Blocks.GRASS_BLOCK);
        h.setBlock(origin.above(), Blocks.POPPY);
        h.assertTrue(place(h, oak, origin, 3L), "oak did not grow through a poppy");
        h.assertBlockPresent(Blocks.OAK_LOG, origin.above());

        clearAbove(h, 2);
        h.setBlock(origin.above(), Blocks.POPPY);
        withSwitch(ParityConfig.NATIVE_TREES_REPLACE_FLOWERS, false, () -> h.assertTrue(!place(h, oak, origin, 3L), "switch off: 1.21.1 oak grew through a poppy"));
        h.assertBlockPresent(Blocks.POPPY, origin.above());
        h.succeed();
    }

    /** Native 26.2: bone meal is refused when pos.above(oak base height 4) is above the build limit. */
    @GameTest(template = T)
    public static void flora_e_sapling_bonemeal_build_limit(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        SaplingBlock sapling = (SaplingBlock) Blocks.OAK_SAPLING;
        BlockPos base = h.absolutePos(new BlockPos(8, 2, 8));
        BlockPos high = new BlockPos(base.getX(), level.getMaxBuildHeight() - 2, base.getZ());
        h.assertTrue(sapling.isValidBonemealTarget(level, base, sapling.defaultBlockState()), "normal sapling refused bone meal");
        h.assertTrue(!sapling.isValidBonemealTarget(level, high, sapling.defaultBlockState()), "sapling 2 below the build limit took bone meal");
        withSwitch(ParityConfig.NATIVE_SAPLING_BONEMEAL, false,
            () -> h.assertTrue(sapling.isValidBonemealTarget(level, high, sapling.defaultBlockState()), "switch off: 1.21.1 always valid"));
        h.succeed();
    }
}
