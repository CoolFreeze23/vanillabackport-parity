package com.coolfreeze23.vbparity.etrade;

import com.blackgear.vanillabackport.common.registries.blocks.ModBlocks;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

/**
 * ED-3: 26.3-pre-1 composts through {@code ContextIntProviders.compostable(blocks, n)}: an empty composter always gains
 * a layer, any other level rolls the weighted list {@code {1: n, 0: 100 - n}} (WeightedList.getRandomOrThrow:
 * {@code nextInt(100)}, entry 1 first). Only the Wilderness Bound items come from 26.3; their n are
 * {@code COMPOSTABLE_LOW} 30 (poplar leaves, poplar sapling, red shrub), {@code COMPOSTABLE_MEDIUM} 65 (shelf mushroom)
 * and {@code COMPOSTABLE_MEDIUM_HIGH} 85 (straw bed), from {@code Items}.
 */
public final class NativeComposter {
    private static final Map<Supplier<Block>, Integer> WILDERNESS_BOUND = Map.of(
        ModBlocks.RED_POPLAR_LEAVES, 30,
        ModBlocks.ORANGE_POPLAR_LEAVES, 30,
        ModBlocks.YELLOW_POPLAR_LEAVES, 30,
        ModBlocks.POPLAR_SAPLING, 30,
        ModBlocks.RED_SHRUB, 30,
        ModBlocks.SHELF_MUSHROOM, 65,
        ModBlocks.STRAW_BED, 85);
    private static volatile Map<Item, Integer> byItem;

    private NativeComposter() {
    }

    /** The 26.3 weighted-list n for this item, or -1 when the item rolls like 26.2 (or the switch is off). */
    public static int weightedPercent(ItemStack stack) {
        if (!ParityConfig.NATIVE_COMPOSTER_ROLL.get()) {
            return -1;
        }
        Map<Item, Integer> map = byItem;
        if (map == null) {
            java.util.HashMap<Item, Integer> m = new java.util.HashMap<>();
            WILDERNESS_BOUND.forEach((block, n) -> m.put(block.get().asItem(), n));
            byItem = map = Map.copyOf(m);
        }
        return map.getOrDefault(stack.getItem(), -1);
    }
}
