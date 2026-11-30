package com.coolfreeze23.vbparity.sweep.sys;

import net.minecraft.nbt.CompoundTag;

/** The native per-entity {@code data} compound (26.2 {@code Entity.customData}), kept by the systems entity package. */
public interface EntityCustomData {
    CompoundTag vbp$customData();

    void vbp$setCustomData(CompoundTag data);
}
