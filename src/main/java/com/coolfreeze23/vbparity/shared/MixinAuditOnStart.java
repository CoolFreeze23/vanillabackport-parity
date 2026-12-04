package com.coolfreeze23.vbparity.shared;

import com.coolfreeze23.vbparity.VBParity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

/**
 * Support check for packs and testers: with -Dvbparity.mixinAudit=true the server applies every mixin of this mod at
 * start, so a target that no longer matches the running game shows up at once instead of the first
 * time its class loads. Does nothing without the property.
 */
@EventBusSubscriber(modid = VBParity.MOD_ID)
public final class MixinAuditOnStart {
    private MixinAuditOnStart() {
    }

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        if (!Boolean.getBoolean("vbparity.mixinAudit")) {
            return;
        }
        MixinAudit.run("server");
    }
}
