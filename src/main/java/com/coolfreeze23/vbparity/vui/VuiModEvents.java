package com.coolfreeze23.vbparity.vui;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import java.nio.file.Files;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.event.AddPackFindersEvent;

@EventBusSubscriber(modid = "vbparity", bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class VuiModEvents {
    private VuiModEvents() {
    }

    /**
     * The chunk shaders with native sampling and fade-in: inside the native_fog pack while native_fog is on, otherwise
     * this pack (the 1.21.1 shaders plus the same additions).
     */
    @SubscribeEvent
    public static void addPacks(AddPackFindersEvent event) {
        if (event.getPackType() != PackType.CLIENT_RESOURCES) {
            return;
        }
        if (ParityConfig.NATIVE_FOG.get() || !(ParityConfig.NATIVE_CHUNK_FADE.get() || ParityConfig.NATIVE_TEXTURE_FILTERING.get())) {
            return;
        }
        var file = ModList.get().getModFileById("vbparity").getFile();
        if (Files.exists(file.findResource("resourcepacks", "vui_terrain", "pack.mcmeta"))) {
            event.addPackFinders(ResourceLocation.fromNamespaceAndPath("vbparity", "resourcepacks/vui_terrain"), PackType.CLIENT_RESOURCES,
                Component.literal("VB Parity: native terrain sampling"), PackSource.BUILT_IN, true, Pack.Position.TOP);
        }
    }

    @SubscribeEvent
    public static void clientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            if (!NativeOptions.on()) {
                return;
            }
            Minecraft mc = Minecraft.getInstance();
            // Native has no touchscreen mode.
            mc.options.touchscreen().set(false);
            LeavesCutout.cutout = NativeOptions.CUTOUT_LEAVES.get();
            NativeOptions.syncGraphicsMode();
        });
    }
}
