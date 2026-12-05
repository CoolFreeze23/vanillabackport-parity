package com.coolfreeze23.vbparity.fformats.client;

import com.coolfreeze23.vbparity.fformats.format.ClientBridge;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;

/**
 * Client mod-bus hooks of the data-driven client formats: item definitions are read with the models (so the models they
 * name are baked as standalone models) and bound once baking completes; equipment assets reload with the resources.
 */
@EventBusSubscriber(modid = "vbparity", bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class FFormatsClient {
    private FFormatsClient() {
    }

    @SubscribeEvent
    public static void clientSetup(FMLClientSetupEvent event) {
        ClientBridge.Holder.INSTANCE = new ClientBridgeImpl();
    }

    @SubscribeEvent
    public static void registerModels(ModelEvent.RegisterAdditional event) {
        for (ResourceLocation id : ItemDefinitions.load(Minecraft.getInstance().getResourceManager())) {
            event.register(ModelResourceLocation.standalone(id));
        }
    }

    @SubscribeEvent
    public static void bakingCompleted(ModelEvent.BakingCompleted event) {
        ItemDefinitions.bind(event.getModels());
    }

    @SubscribeEvent
    public static void registerReloadListeners(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener((ResourceManagerReloadListener) EquipmentAssets::reload);
    }
}
