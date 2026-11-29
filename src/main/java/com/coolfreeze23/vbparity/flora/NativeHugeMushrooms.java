package com.coolfreeze23.vbparity.flora;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;

/**
 * TBLK-203: native AbstractHugeMushroomFeature#placeMushroomBlock. A stem or cap block only goes where the current block is
 * air or in #minecraft:replaceable_by_mushrooms (1.21.1: anything that is not a full solid-render block). Natively the
 * provider's state is picked for every position before that check, so a skipped position still takes the provider's
 * random draws; the 1.21.1 loops only pick it when placing, so a skip burns one pick here.
 */
public final class NativeHugeMushrooms {
    public static final TagKey<Block> REPLACEABLE_BY_MUSHROOMS = TagKey.create(Registries.BLOCK, ResourceLocation.withDefaultNamespace("replaceable_by_mushrooms"));

    private NativeHugeMushrooms() {
    }

    public static boolean enabled() {
        return ParityConfig.NATIVE_HUGE_MUSHROOMS.get();
    }

    /** The 1.21.1 "do not place" test ({@code isSolidRender}) replaced by native's, burning the provider pick on a skip. */
    public static boolean blocked(BlockState current, BlockStateProvider provider, RandomSource random, BlockPos origin) {
        boolean place = current.isAir() || current.is(REPLACEABLE_BY_MUSHROOMS);
        if (!place) {
            provider.getState(random, origin);
        }
        return !place;
    }
}
