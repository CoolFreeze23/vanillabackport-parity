package com.coolfreeze23.vbparity.hostile;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

/** The current game's tags that 1.21.1 hard-codes. The tag files ship in this mod with native's contents. */
public final class HostileTags {
    public static final TagKey<Item> GAZE_DISGUISE_EQUIPMENT = TagKey.create(Registries.ITEM, ResourceLocation.withDefaultNamespace("gaze_disguise_equipment"));

    private HostileTags() {
    }
}
