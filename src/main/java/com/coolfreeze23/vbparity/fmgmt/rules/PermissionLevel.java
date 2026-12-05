package com.coolfreeze23.vbparity.fmgmt.rules;

import com.mojang.serialization.Codec;
import net.minecraft.util.Mth;

/** The current game's {@code PermissionLevel.INT_CODEC}: an op level 0..4, out-of-range numbers clamped. */
public final class PermissionLevel {
    public static final Codec<Integer> INT_CODEC = Codec.INT.xmap(PermissionLevel::clamp, level -> level);

    private PermissionLevel() {
    }

    public static int clamp(int level) {
        return Mth.clamp(level, 0, 4);
    }
}
