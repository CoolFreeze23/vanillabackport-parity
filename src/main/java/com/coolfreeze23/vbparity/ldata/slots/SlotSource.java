package com.coolfreeze23.vbparity.ldata.slots;

import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootContextUser;

/** Port of native {@code net.minecraft.world.item.slot.SlotSource}. */
public interface SlotSource extends LootContextUser {
    MapCodec<? extends SlotSource> codec();

    SlotCollection provide(LootContext context);
}
