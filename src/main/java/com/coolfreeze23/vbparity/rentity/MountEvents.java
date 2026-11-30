package com.coolfreeze23.vbparity.rentity;

import com.coolfreeze23.vbparity.engine.NativeRiding;
import java.util.function.Supplier;

/**
 * Delegates silent mounting to {@link NativeRiding} (one unified implementation for both entity and engine call sites).
 */
public final class MountEvents {
    private MountEvents() {
    }

    public static boolean silent() {
        return NativeRiding.isSilent();
    }

    public static boolean silently(Supplier<Boolean> body) {
        return NativeRiding.silently(body::get);
    }
}
