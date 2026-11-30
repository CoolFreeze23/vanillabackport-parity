package com.coolfreeze23.vbparity.vui.debug;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;

/** Native DebugScreenEntryStatus. */
public enum DebugEntryStatus implements StringRepresentable {
    ALWAYS_ON("alwaysOn"),
    IN_OVERLAY("inOverlay"),
    NEVER("never");

    public static final Codec<DebugEntryStatus> CODEC = StringRepresentable.fromEnum(DebugEntryStatus::values);
    private final String name;

    DebugEntryStatus(String name) {
        this.name = name;
    }

    @Override
    public String getSerializedName() {
        return this.name;
    }
}
