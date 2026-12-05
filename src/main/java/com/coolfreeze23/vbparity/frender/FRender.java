package com.coolfreeze23.vbparity.frender;

import com.coolfreeze23.vbparity.shared.ParityConfig;

/** Switches of the final rendering round (all in the {@code native_render} config section). */
public final class FRender {
    private FRender() {
    }

    public static boolean particleCap() {
        return ParityConfig.on(ParityConfig.NATIVE_PARTICLE_CAP);
    }

    public static boolean blockVariantPick() {
        return ParityConfig.on(ParityConfig.NATIVE_BLOCK_VARIANT_PICK);
    }

    public static boolean smoothLighting() {
        return ParityConfig.on(ParityConfig.NATIVE_SMOOTH_LIGHTING);
    }

    public static boolean atlasMipmaps() {
        return ParityConfig.on(ParityConfig.NATIVE_ATLAS_MIPMAPS);
    }

    public static boolean mipmaps() {
        return ParityConfig.on(ParityConfig.NATIVE_MIPMAPS);
    }

    public static boolean glintScale() {
        return ParityConfig.on(ParityConfig.NATIVE_GLINT_SCALE);
    }

    public static boolean entityShadows() {
        return ParityConfig.on(ParityConfig.NATIVE_ENTITY_SHADOWS);
    }

    public static boolean fireOverlayLight() {
        return ParityConfig.on(ParityConfig.NATIVE_FIRE_OVERLAY_LIGHT);
    }

    public static boolean tntRender() {
        return ParityConfig.on(ParityConfig.NATIVE_TNT_RENDER);
    }

    public static boolean crossedArmsItem() {
        return ParityConfig.on(ParityConfig.NATIVE_CROSSED_ARMS_ITEM);
    }

    public static boolean stuckItems() {
        return ParityConfig.on(ParityConfig.NATIVE_STUCK_ITEMS);
    }

    public static boolean particleColours() {
        return ParityConfig.on(ParityConfig.NATIVE_PARTICLE_COLOURS);
    }

    public static boolean entityCulling() {
        return ParityConfig.on(ParityConfig.NATIVE_ENTITY_CULLING);
    }

    public static boolean clockDimension() {
        return ParityConfig.on(ParityConfig.NATIVE_CLOCK_DIMENSION);
    }

    public static boolean dragonDeath() {
        return ParityConfig.on(ParityConfig.NATIVE_DRAGON_DEATH);
    }
}
