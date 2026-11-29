package com.coolfreeze23.vbparity.vblocks;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.Fluid;

/**
 * VBLK-D02: native 26.2 behaviour tags. Shipped with the same members as 1.21.1's hard-coded checks
 * (tools/gen_vblocks_tags.py); the call sites OR (or, for cannot_* tags, AND NOT) them in, so datapack additions
 * work. Removals from the old hard-coded sets cannot be honoured. Owned elsewhere: #dirt, supports_vegetation,
 * supports_stem_fruit, supports_sugar_cane (engine/rng).
 */
public final class NativeBlockTags {
    public static final TagKey<Block> SUPPORTS_CROPS = block("supports_crops");
    public static final TagKey<Block> SUPPORTS_MELON_STEM = block("supports_melon_stem");
    public static final TagKey<Block> SUPPORTS_PUMPKIN_STEM = block("supports_pumpkin_stem");
    public static final TagKey<Block> SUPPORTS_SUGAR_CANE_ADJACENTLY = block("supports_sugar_cane_adjacently");
    public static final TagKey<Block> SUPPORTS_CACTUS = block("supports_cactus");
    public static final TagKey<Block> SUPPORTS_BAMBOO = block("supports_bamboo");
    public static final TagKey<Block> SUPPORTS_NETHER_WART = block("supports_nether_wart");
    public static final TagKey<Block> SUPPORTS_WITHER_ROSE = block("supports_wither_rose");
    public static final TagKey<Block> SUPPORTS_COCOA = block("supports_cocoa");
    public static final TagKey<Block> SUPPORTS_CHORUS_PLANT = block("supports_chorus_plant");
    public static final TagKey<Block> SUPPORTS_CHORUS_FLOWER = block("supports_chorus_flower");
    public static final TagKey<Block> CANNOT_SUPPORT_KELP = block("cannot_support_kelp");
    public static final TagKey<Block> CANNOT_SUPPORT_SEAGRASS = block("cannot_support_seagrass");
    public static final TagKey<Block> CANNOT_SUPPORT_SNOW_LAYER = block("cannot_support_snow_layer");
    public static final TagKey<Block> SUPPORT_OVERRIDE_SNOW_LAYER = block("support_override_snow_layer");
    public static final TagKey<Block> SUPPORTS_BIG_DRIPLEAF = block("supports_big_dripleaf");
    public static final TagKey<Block> SUPPORTS_SMALL_DRIPLEAF = block("supports_small_dripleaf");
    public static final TagKey<Block> SUPPORTS_LILY_PAD = block("supports_lily_pad");
    public static final TagKey<Block> SUPPORTS_AZALEA = block("supports_azalea");
    public static final TagKey<Block> SUPPORTS_MANGROVE_PROPAGULE = block("supports_mangrove_propagule");
    public static final TagKey<Block> SUPPORTS_HANGING_MANGROVE_PROPAGULE = block("supports_hanging_mangrove_propagule");
    public static final TagKey<Block> SUPPORTS_CRIMSON_FUNGUS = block("supports_crimson_fungus");
    public static final TagKey<Block> SUPPORTS_WARPED_FUNGUS = block("supports_warped_fungus");
    public static final TagKey<Block> SUPPORTS_CRIMSON_ROOTS = block("supports_crimson_roots");
    public static final TagKey<Block> SUPPORTS_WARPED_ROOTS = block("supports_warped_roots");
    public static final TagKey<Block> SUPPORTS_NETHER_SPROUTS = block("supports_nether_sprouts");
    public static final TagKey<Block> SUPPORTS_DRY_VEGETATION = block("supports_dry_vegetation");
    public static final TagKey<Block> SUPPORTS_FROGSPAWN = block("supports_frogspawn");
    public static final TagKey<Block> OVERRIDES_MUSHROOM_LIGHT_REQUIREMENT = block("overrides_mushroom_light_requirement");
    public static final TagKey<Block> PREVENTS_NEARBY_LEAF_DECAY = block("prevents_nearby_leaf_decay");
    public static final TagKey<Block> ENABLES_BUBBLE_COLUMN_PUSH_UP = block("enables_bubble_column_push_up");
    public static final TagKey<Block> ENABLES_BUBBLE_COLUMN_DRAG_DOWN = block("enables_bubble_column_drag_down");
    public static final TagKey<Fluid> BUBBLE_COLUMN_CAN_OCCUPY = fluid("bubble_column_can_occupy");
    public static final TagKey<Fluid> FLUID_SUPPORTS_FROGSPAWN = fluid("supports_frogspawn");
    public static final TagKey<Fluid> FLUID_SUPPORTS_LILY_PAD = fluid("supports_lily_pad");
    public static final TagKey<Item> BREWING_FUEL = item("brewing_fuel");
    public static final TagKey<Item> FURNACE_MINECART_FUEL = item("furnace_minecart_fuel");

    private NativeBlockTags() {
    }

    private static TagKey<Block> block(String name) {
        return TagKey.create(Registries.BLOCK, ResourceLocation.withDefaultNamespace(name));
    }

    private static TagKey<Fluid> fluid(String name) {
        return TagKey.create(Registries.FLUID, ResourceLocation.withDefaultNamespace(name));
    }

    private static TagKey<Item> item(String name) {
        return TagKey.create(Registries.ITEM, ResourceLocation.withDefaultNamespace(name));
    }
}
