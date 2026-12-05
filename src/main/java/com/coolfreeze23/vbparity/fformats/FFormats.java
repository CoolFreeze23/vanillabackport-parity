package com.coolfreeze23.vbparity.fformats;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.resources.ResourceLocation;

/**
 * FIN-RENDER-14: the current game's data-driven client formats on 1.21.1. Item definitions
 * ({@code assets/<ns>/items/*.json}, with their model types, properties, tints and special models) and equipment assets
 * ({@code assets/<ns>/equipment/*.json}). Behind {@code native_item_model_definitions}.
 */
public final class FFormats {
    private FFormats() {
    }

    public static boolean on() {
        try {
            return ParityConfig.NATIVE_ITEM_MODEL_DEFINITIONS.get();
        } catch (IllegalStateException notLoaded) {
            return true;
        }
    }

    /** A pack's definition or asset for the id, only while the switch is on (off: the 1.21.1 path everywhere). */
    @Nullable
    public static <V> V lookup(Map<ResourceLocation, V> loaded, @Nullable ResourceLocation id) {
        return id == null || loaded.isEmpty() || !on() ? null : loaded.get(id);
    }
}
