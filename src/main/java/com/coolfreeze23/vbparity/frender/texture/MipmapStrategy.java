package com.coolfreeze23.vbparity.frender.texture;

import java.util.Locale;

/** The current game's MipmapStrategy ({@code mipmap_strategy} in a texture's .mcmeta). */
public enum MipmapStrategy {
    AUTO,
    MEAN,
    CUTOUT,
    STRICT_CUTOUT,
    DARK_CUTOUT;

    /** The strategy for a serialized name, or null when unknown. */
    public static MipmapStrategy byName(String name) {
        for (MipmapStrategy strategy : values()) {
            if (strategy.name().toLowerCase(Locale.ROOT).equals(name)) {
                return strategy;
            }
        }
        return null;
    }
}
