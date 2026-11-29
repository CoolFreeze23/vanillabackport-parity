package com.coolfreeze23.vbparity.animals.tame;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

/** PAS-TN-14: native item tags for collar dyes and panda ground food. */
public final class CollarTags {
    public static final TagKey<Item> CAT_COLLAR_DYES = tag("cat_collar_dyes");
    public static final TagKey<Item> WOLF_COLLAR_DYES = tag("wolf_collar_dyes");
    public static final TagKey<Item> PANDA_EATS_FROM_GROUND = tag("panda_eats_from_ground");

    private CollarTags() {
    }

    private static TagKey<Item> tag(String path) {
        return TagKey.create(Registries.ITEM, ResourceLocation.withDefaultNamespace(path));
    }
}
