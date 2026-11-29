package com.coolfreeze23.vbparity.vclient;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.neoforged.neoforge.common.ModConfigSpec;

/** Reads a switch on hot paths that can run before the common config is loaded (then: off, i.e. 1.21.1). */
public final class Switch {
    private Switch() {
    }

    public static boolean on(ModConfigSpec.BooleanValue value) {
        return ParityConfig.SPEC.isLoaded() && value.get();
    }
}
