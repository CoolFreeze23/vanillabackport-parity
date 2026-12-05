package com.coolfreeze23.vbparity.lclient;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.vclient.Switch;

/** Switches read by the leftover client round (existing area switches plus native_multiplayer_options and native_dropped_items). */
public final class LClient {
    private LClient() {
    }

    public static boolean soundEngine() {
        return Switch.on(ParityConfig.NATIVE_SOUND_ENGINE);
    }

    public static boolean hand() {
        return Switch.on(ParityConfig.NATIVE_HAND_ANIMATION);
    }

    public static boolean mobModels() {
        return Switch.on(ParityConfig.NATIVE_MOB_MODELS);
    }

    public static boolean blockEntityRenderers() {
        return Switch.on(ParityConfig.NATIVE_BLOCK_ENTITY_RENDERERS);
    }

    public static boolean droppedItems() {
        return Switch.on(ParityConfig.NATIVE_DROPPED_ITEMS);
    }

    public static boolean cursorShapes() {
        return Switch.on(ParityConfig.NATIVE_CURSOR_SHAPES);
    }
}
