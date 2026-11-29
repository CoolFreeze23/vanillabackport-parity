package com.coolfreeze23.vbparity.undead;

import net.minecraft.world.entity.ai.navigation.AmphibiousPathNavigation;

/** HOS-Z06: the native amphibious navigation each drowned carries (DrownedNativeMixin). */
public interface AmphibiousDrowned {
    AmphibiousPathNavigation vbp$amphibiousNavigation();

    /** Makes the amphibious navigation the drowned's navigation while native_drowned_navigation is on. */
    void vbp$useAmphibiousNavigation();
}
