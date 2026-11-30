package com.coolfreeze23.vbparity.vui.menu;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;

/** Game-bus side of {@link NativeMenus} and {@link NativeGameRules}. */
@EventBusSubscriber(modid = "vbparity")
public final class NativeMenuEvents {
    private NativeMenuEvents() {
    }

    @SubscribeEvent
    public static void onDatapackSync(OnDatapackSyncEvent event) {
        NativeMenus.onDatapackSync(event);
    }
}
