package com.coolfreeze23.vbparity.animals.ground;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.Fluid;

/** PAS-GW-14 / VBLK-D02: native {@code supports_frogspawn} fluid and block tags (FrogspawnTagMixin is the one mayPlaceOn hook). */
public final class Frogspawn {
    public static final TagKey<Fluid> FLUID = com.coolfreeze23.vbparity.vblocks.NativeBlockTags.FLUID_SUPPORTS_FROGSPAWN;
    public static final TagKey<Block> BLOCK = com.coolfreeze23.vbparity.vblocks.NativeBlockTags.SUPPORTS_FROGSPAWN;

    private Frogspawn() {
    }

    public static boolean supports(BlockGetter level, BlockPos pos) {
        return level.getFluidState(pos).is(FLUID) || level.getBlockState(pos).is(BLOCK);
    }
}
