package com.coolfreeze23.vbparity.systems.component.client;

import com.coolfreeze23.vbparity.VBParity;
import com.coolfreeze23.vbparity.systems.component.LazyTagSet;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;

/** Gives the lazily resolved default components the client's registries while connected (not on an integrated server's own thread). */
@EventBusSubscriber(modid = VBParity.MOD_ID, value = Dist.CLIENT)
public final class ComponentClient {
    private ComponentClient() {
    }

    @SubscribeEvent
    static void onLogin(ClientPlayerNetworkEvent.LoggingIn event) {
        if (LazyTagSet.access() == null) {
            LazyTagSet.setAccess(event.getPlayer().registryAccess());
        }
    }

    @SubscribeEvent
    static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        if (net.minecraft.client.Minecraft.getInstance().getSingleplayerServer() == null) {
            LazyTagSet.setAccess(null);
        }
    }
}
