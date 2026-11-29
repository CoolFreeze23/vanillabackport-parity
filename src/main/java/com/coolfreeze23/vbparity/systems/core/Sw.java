package com.coolfreeze23.vbparity.systems.core;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Reads a switch; before the config is loaded (early bootstrap paths) a switch reads as its default, on. */
public final class Sw {
    private Sw() {
    }

    public static boolean on(ModConfigSpec.BooleanValue value) {
        try {
            return value.get();
        } catch (IllegalStateException notLoaded) {
            return true;
        }
    }
}
