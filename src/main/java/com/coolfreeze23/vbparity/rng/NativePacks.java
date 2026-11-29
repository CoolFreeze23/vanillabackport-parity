package com.coolfreeze23.vbparity.rng;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.event.AddPackFindersEvent;

/**
 * Built-in packs for the native data and assets that also change vanilla content. Each one is added (always on, on
 * top) only while its ParityConfig switch is on, so with the switch off the 1.21.1 file underneath applies unchanged.
 * Data packs are picked up when a world loads, resource packs when resources load.
 */
@EventBusSubscriber(modid = "vbparity", bus = EventBusSubscriber.Bus.MOD)
public final class NativePacks {
    private NativePacks() {
    }

    @SubscribeEvent
    public static void onAddPackFinders(AddPackFindersEvent event) {
        add(event, PackType.SERVER_DATA, "native_wolf_armor_shearing", ParityConfig.NATIVE_WOLF_ARMOR_SHEARING);
        add(event, PackType.SERVER_DATA, "native_vanilla_tags", ParityConfig.NATIVE_VANILLA_TAGS);
    }

    private static void add(AddPackFindersEvent event, PackType type, String name, ModConfigSpec.BooleanValue sw) {
        if (event.getPackType() != type || !ParityConfig.on(sw)) {
            return;
        }
        event.addPackFinders(ResourceLocation.fromNamespaceAndPath("vbparity", "resourcepacks/" + name), type,
            Component.literal("VanillaBackport Parity: " + name), PackSource.BUILT_IN, true, Pack.Position.TOP);
    }
}
