package com.coolfreeze23.vbparity.player;

import net.minecraft.world.level.storage.loot.parameters.LootContextParamSet;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

/**
 * VP-UI20: archaeology rolls with the brush as the tool. (VP-TW17, the carve/pumpkin and harvest/beehive drops, is
 * vblocks.BlockInteractLoot, the one dropFromBlockInteractLootTable.)
 */
public final class ArchaeologyLoot {
    /** Native requires origin, this_entity and tool. */
    public static final LootContextParamSet ARCHAEOLOGY_WITH_TOOL = LootContextParamSet.builder()
        .required(LootContextParams.ORIGIN).optional(LootContextParams.THIS_ENTITY).optional(LootContextParams.TOOL).build();

    private ArchaeologyLoot() {
    }
}
