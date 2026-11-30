package com.coolfreeze23.vbparity.vclient.ber;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.vclient.Switch;

/** Block-entity renderers as in 26.2 (switch {@code native_block_entity_renderers}). */
public final class NativeBer {
    private NativeBer() {
    }

    public static boolean on() {
        return Switch.on(ParityConfig.NATIVE_BLOCK_ENTITY_RENDERERS);
    }
}
