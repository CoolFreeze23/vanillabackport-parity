package com.coolfreeze23.vbparity.vadult;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.vclient.Switch;

/**
 * Adult model shapes of the current game that 1.21.1 still draws differently (switch {@code native_mob_models}):
 * axolotl animation blending, blaze rod spacing, wolf right legs, turtle legs and egg lift, zombified piglin right ear,
 * parched arm spacing, witch nose wobble, guardian eye smoothing, medium salmon offset, ender dragon roll pivot,
 * medium pufferfish fins.
 */
public final class AdultModels {
    private AdultModels() {
    }

    public static boolean on() {
        return Switch.on(ParityConfig.NATIVE_MOB_MODELS);
    }
}
