package com.coolfreeze23.vbparity.ldata.worldgen;

import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.GeodeBlockSettings;
import net.minecraft.world.level.levelgen.Heightmap;

/** DATA-F05: line ports of the native worldgen tests used by the {@code ldata.mixin} feature mixins. */
public final class WorldgenPredicates {
    private WorldgenPredicates() {
    }

    /** Native {@code SpeleothemUtils.isBaseOrLava(state, DRIPSTONE_BLOCK, replaceableBlocks)}. */
    public static Predicate<BlockState> dripstoneBaseOrLava(NativeFeatureFields.BlockList replaceable) {
        return state -> state.is(Blocks.DRIPSTONE_BLOCK) || replaceable.test(state) || state.is(Blocks.LAVA);
    }

    /** Native {@code RootSystemFeature.spaceForTree}'s level test (only when {@code levelTestDistance > 0}). */
    public static boolean rootLevelTest(WorldGenLevel level, BlockPos pos, int levelTestDistance, int maxLevelDeviation) {
        if (levelTestDistance <= 0) {
            return true;
        }
        BlockPos.MutableBlockPos cornerPos = pos.mutable();
        for (int i = 0; i < 4; i++) {
            cornerPos.move(Direction.from2DDataValue(i), levelTestDistance);
            BlockState below = level.getBlockState(cornerPos.below(maxLevelDeviation));
            BlockState above = level.getBlockState(cornerPos.above(maxLevelDeviation));
            if (below.isAir() || !above.isAir()) {
                return false;
            }
            cornerPos.set(pos);
        }
        return true;
    }

    /** Native {@code placeDirtAndTree}: {@code level.getHeight(WORLD_SURFACE, pos) < pos.getY()} stops the climb. */
    public static boolean aboveWorldSurface(WorldGenLevel level, BlockPos pos) {
        return level.getHeight(Heightmap.Types.WORLD_SURFACE, pos.getX(), pos.getZ()) < pos.getY();
    }

    /** Native {@code state.is(blockSettings.invalidBlocks())}: the configuration's list, not a fixed tag. */
    public static boolean geodeInvalid(GeodeBlockSettings settings, BlockState state) {
        NativeFeatureFields.GeodeFields fields = NativeFeatureFields.of(settings, NativeFeatureFields.GeodeFields.class);
        if (fields != null && fields.invalidBlocks() != null) {
            return fields.invalidBlocks().test(state);
        }
        return state.is(settings.invalidBlocks);
    }

    /** Native {@code s -> s.is(replaceable)}. */
    public static Predicate<BlockState> in(NativeFeatureFields.BlockList list) {
        return list::test;
    }

    /** Native {@code s -> !s.is(cantReplace)}. */
    public static Predicate<BlockState> notIn(NativeFeatureFields.BlockList list) {
        return state -> !list.test(state);
    }
}
