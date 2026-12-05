package com.coolfreeze23.vbparity.fui;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.vclient.Switch;

/** Switches of the final client/UI round. Screen and HUD fixes sit under native_screens. */
public final class FuiSwitches {
    private FuiSwitches() {
    }

    public static boolean screens() {
        return Switch.on(ParityConfig.NATIVE_SCREENS);
    }

    public static boolean itemTooltips() {
        return Switch.on(ParityConfig.NATIVE_ITEM_TOOLTIPS);
    }

    public static boolean elytraWings() {
        return Switch.on(ParityConfig.NATIVE_ELYTRA_WING_SMOOTHING);
    }
}
