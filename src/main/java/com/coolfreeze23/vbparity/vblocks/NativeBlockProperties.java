package com.coolfreeze23.vbparity.vblocks;

import java.util.Set;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import org.jetbrains.annotations.Nullable;

/** Native block property values for vanilla blocks (VBLK-P01, P02, P06, P07). */
public final class NativeBlockProperties {
    private static Set<Block> noToolBlocks;

    private NativeBlockProperties() {
    }

    /**
     * VBLK-P01/P02: blocks whose native Properties dropped requiresCorrectToolForDrops (Blocks.java 26.2): the stone,
     * light/heavy weighted and polished blackstone pressure plates, iron door, brewing stand, ender chest, bell,
     * lantern, soul lantern, and the eight copper doors. Copper trapdoors still need a tool.
     */
    public static boolean noToolNeeded(Block block) {
        Set<Block> set = noToolBlocks;
        if (set == null) {
            set = Set.of(
                Blocks.STONE_PRESSURE_PLATE, Blocks.IRON_DOOR, Blocks.BREWING_STAND, Blocks.ENDER_CHEST,
                Blocks.LIGHT_WEIGHTED_PRESSURE_PLATE, Blocks.HEAVY_WEIGHTED_PRESSURE_PLATE, Blocks.BELL, Blocks.LANTERN, Blocks.SOUL_LANTERN,
                Blocks.POLISHED_BLACKSTONE_PRESSURE_PLATE,
                Blocks.COPPER_DOOR, Blocks.EXPOSED_COPPER_DOOR, Blocks.WEATHERED_COPPER_DOOR, Blocks.OXIDIZED_COPPER_DOOR,
                Blocks.WAXED_COPPER_DOOR, Blocks.WAXED_EXPOSED_COPPER_DOOR, Blocks.WAXED_WEATHERED_COPPER_DOOR, Blocks.WAXED_OXIDIZED_COPPER_DOOR
            );
            noToolBlocks = set;
        }
        return set.contains(block);
    }

    /** VBLK-P06/P07: REDSTONE_LAMP is TERRACOTTA_ORANGE; WHEAT is COLOR_YELLOW at age 6 and 7. Null = keep. */
    @Nullable
    public static MapColor mapColor(BlockState state) {
        if (state.is(Blocks.REDSTONE_LAMP)) {
            return MapColor.TERRACOTTA_ORANGE;
        }
        if (state.is(Blocks.WHEAT)) {
            return state.getValue(CropBlock.AGE) >= 6 ? MapColor.COLOR_YELLOW : MapColor.PLANT;
        }
        return null;
    }
}
