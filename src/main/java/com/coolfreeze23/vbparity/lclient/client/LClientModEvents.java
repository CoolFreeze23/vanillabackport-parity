package com.coolfreeze23.vbparity.lclient.client;

import com.coolfreeze23.vbparity.vbabies.humanoid.BabyArmorRenderer;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;

/** Client mod-bus hooks of the leftover client round. */
@EventBusSubscriber(modid = "vbparity", bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class LClientModEvents {
    private LClientModEvents() {
    }

    /**
     * Native looks the baby armour textures up in the current resources (EquipmentAssetManager reloads with them). The
     * add-on's lookup cache is cleared on every resource reload, so a pack added or removed in game is picked up. The
     * dropped-item model boxes are measured again from the reloaded models.
     */
    @SubscribeEvent
    public static void registerReloadListeners(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener((ResourceManagerReloadListener) manager -> {
            BabyArmorRenderer.clearCache();
            NativeDroppedItem.clearCache();
        });
    }
}
