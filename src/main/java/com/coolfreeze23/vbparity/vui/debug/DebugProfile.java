package com.coolfreeze23.vbparity.vui.debug;

import com.mojang.serialization.Codec;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;

/** Native DebugScreenProfile. */
public enum DebugProfile implements StringRepresentable {
    DEFAULT("default", "debug.options.profile.default"),
    PERFORMANCE("performance", "debug.options.profile.performance");

    public static final Codec<DebugProfile> CODEC = StringRepresentable.fromEnum(DebugProfile::values);
    private final String name;
    private final Component displayName;

    DebugProfile(String name, String key) {
        this.name = name;
        this.displayName = Component.translatable(key);
    }

    public Component displayName() {
        return this.displayName;
    }

    @Override
    public String getSerializedName() {
        return this.name;
    }
}
