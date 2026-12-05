package com.coolfreeze23.vbparity.fdata;

import com.coolfreeze23.vbparity.fdata.worldgen.NativeDensityFunctions;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;

/** Final-round data formats: registry entries. */
@EventBusSubscriber(modid = "vbparity", bus = EventBusSubscriber.Bus.MOD)
public final class FdataRegistration {
    private FdataRegistration() {
    }

    /** Vanilla-namespaced density function types go last, and only when no other mod registered the same id. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    static void onRegister(RegisterEvent event) {
        NativeDensityFunctions.register(event);
    }
}
