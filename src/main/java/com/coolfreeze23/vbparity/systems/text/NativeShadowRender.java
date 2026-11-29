package com.coolfreeze23.vbparity.systems.text;

import net.minecraft.util.FormattedCharSequence;

/** SYS-28. Client text rendering state for the current game's per-style shadow colours. */
public final class NativeShadowRender {
    private static final ThreadLocal<Boolean> EXPLICIT_ONLY = ThreadLocal.withInitial(() -> false);

    private NativeShadowRender() {
    }

    /** True inside the extra shadow pass for text drawn without a shadow: only characters with a shadow colour draw. */
    public static boolean explicitOnly() {
        return EXPLICIT_ONLY.get();
    }

    public static void setExplicitOnly(boolean value) {
        EXPLICIT_ONLY.set(value);
    }

    public static boolean hasShadowColor(FormattedCharSequence text) {
        boolean[] found = {false};
        text.accept((position, style, codePoint) -> {
            if (NativeShadow.get(style) != null) {
                found[0] = true;
                return false;
            }
            return true;
        });
        return found[0];
    }
}
