package com.coolfreeze23.vbparity.player;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

/** The current game's tags that the vanilla-player fixes read (the tag files ship in data/minecraft/tags). */
public final class PlayerTags {
    public static final TagKey<Block> CAN_GLIDE_THROUGH = TagKey.create(Registries.BLOCK, ResourceLocation.withDefaultNamespace("can_glide_through"));
    public static final TagKey<Item> MAP_INVISIBILITY_EQUIPMENT = TagKey.create(Registries.ITEM, ResourceLocation.withDefaultNamespace("map_invisibility_equipment"));
    public static final TagKey<Block> SHEARS_EXTREME = TagKey.create(Registries.BLOCK, ResourceLocation.withDefaultNamespace("shears_extreme_breaking_speed"));
    public static final TagKey<Block> SHEARS_MAJOR = TagKey.create(Registries.BLOCK, ResourceLocation.withDefaultNamespace("shears_major_breaking_speed"));
    public static final TagKey<Block> SHEARS_MINOR = TagKey.create(Registries.BLOCK, ResourceLocation.withDefaultNamespace("shears_minor_breaking_speed"));
    public static final TagKey<Item> WOODEN_TOOL_MATERIALS = item("wooden_tool_materials");
    public static final TagKey<Item> STONE_TOOL_MATERIALS = item("stone_tool_materials");
    public static final TagKey<Item> IRON_TOOL_MATERIALS = item("iron_tool_materials");
    public static final TagKey<Item> GOLD_TOOL_MATERIALS = item("gold_tool_materials");
    public static final TagKey<Item> DIAMOND_TOOL_MATERIALS = item("diamond_tool_materials");
    public static final TagKey<Item> NETHERITE_TOOL_MATERIALS = item("netherite_tool_materials");
    public static final TagKey<Item> SHULKER_BOXES = item("shulker_boxes");
    public static final TagKey<Item> DYES = item("dyes");

    private PlayerTags() {
    }

    private static TagKey<Item> item(String path) {
        return TagKey.create(Registries.ITEM, ResourceLocation.withDefaultNamespace(path));
    }
}
