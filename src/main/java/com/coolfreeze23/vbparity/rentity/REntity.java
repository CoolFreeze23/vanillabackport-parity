package com.coolfreeze23.vbparity.rentity;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.neoforged.neoforge.common.ModConfigSpec;

/** Residual entity-engine parity (findings/residual-entity.md). */
public final class REntity {
    private REntity() {
    }

    /** A switch's value; its default while the config is not loaded yet (entities built during bootstrap). */
    public static boolean on(ModConfigSpec.BooleanValue value) {
        return ParityConfig.on(value);
    }
}
