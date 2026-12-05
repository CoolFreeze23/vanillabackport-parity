package com.coolfreeze23.vbparity.ldata.worldgen;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.LakeFeature;

/**
 * DATA-F05 helpers of {@code LakePredicatesMixin}. Native's shell loop returns false for a cell that fails
 * {@code can_place_feature}, after its two tag-free tests (liquid above y 4, non-solid non-fluid below), all without
 * side effects. 1.21.1 keeps only the two tests, so a failing cell's reads return a liquid that is not the lake's fluid:
 * above y 4 {@code liquid()} fails the lake, below it {@code !isSolid() && read != fluid} does: the same "return false".
 */
public final class LakeShell {
    /** The lake's fluid state of the current {@code place} call. */
    public static final ThreadLocal<BlockState> FLUID = new ThreadLocal<>();
    /** The position of the last fill / barrier / ice read of the current {@code place} call. */
    public static final ThreadLocal<BlockPos> POS = new ThreadLocal<>();

    private LakeShell() {
    }

    public static BlockState shell(LakeFeature.Configuration config, WorldGenLevel level, BlockPos pos, BlockState read) {
        NativeFeatureFields.LakeFields fields = NativeFeatureFields.of(config, NativeFeatureFields.LakeFields.class);
        if (fields == null || fields.canPlaceFeature() == null || fields.canPlaceFeature().test(level, pos)) {
            return read;
        }
        BlockState water = Blocks.WATER.defaultBlockState();
        return water == FLUID.get() ? Blocks.LAVA.defaultBlockState() : water;
    }
}
