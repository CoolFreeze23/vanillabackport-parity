package com.coolfreeze23.vbparity.engine;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import java.util.function.BooleanSupplier;

/**
 * ENG-D01: native {@code startRiding(vehicle, force, sendEventAndTriggers)}. Call sites that pass
 * {@code sendEventAndTriggers = false} natively (loading, login, dimension change, conversions, jockey spawns) run inside
 * {@link #silently}, and the mount game event and START_RIDING trigger are skipped while silent.
 */
public final class NativeRiding {
    private static final ThreadLocal<int[]> SILENT = ThreadLocal.withInitial(() -> new int[1]);

    private NativeRiding() {
    }

    public static boolean on() {
        return ParityConfig.on(ParityConfig.NATIVE_MOUNT_EVENTS);
    }

    public static boolean isSilent() {
        return SILENT.get()[0] > 0;
    }

    public static boolean silently(BooleanSupplier mount) {
        if (!on()) {
            return mount.getAsBoolean();
        }
        int[] depth = SILENT.get();
        depth[0]++;
        try {
            return mount.getAsBoolean();
        } finally {
            depth[0]--;
        }
    }
}
