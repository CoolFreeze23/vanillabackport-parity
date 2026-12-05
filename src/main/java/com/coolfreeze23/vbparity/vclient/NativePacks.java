package com.coolfreeze23.vbparity.vclient;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import java.nio.file.Files;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.event.AddPackFindersEvent;

/**
 * Built-in resource packs, one per client switch whose assets replace 1.21.1 vanilla files (sounds.json entries,
 * textures, models, shaders, lang). A pack is shipped in the jar under {@code resourcepacks/<switch>} and is added,
 * always on, only while its switch is on, so turning a switch off (and restarting) brings the 1.21.1 assets back.
 * Assets at paths 1.21.1 doesn't have live in the mod's normal resources instead.
 */
@EventBusSubscriber(modid = "vbparity", bus = EventBusSubscriber.Bus.MOD)
public final class NativePacks {
    private NativePacks() {
    }

    /** Switch name (= pack folder) to switch, in pack order: later packs sit above earlier ones. */
    static Map<String, ModConfigSpec.BooleanValue> packs() {
        Map<String, ModConfigSpec.BooleanValue> m = new LinkedHashMap<>();
        m.put("native_sound_data", ParityConfig.NATIVE_SOUND_DATA);
        m.put("native_music", ParityConfig.NATIVE_MUSIC);
        m.put("native_lang", ParityConfig.NATIVE_LANG);
        m.put("native_textures", ParityConfig.NATIVE_TEXTURES);
        m.put("native_block_models", ParityConfig.NATIVE_BLOCK_MODELS);
        m.put("native_mob_models", ParityConfig.NATIVE_MOB_MODELS);
        m.put("native_baby_models", ParityConfig.NATIVE_BABY_MODELS);
        m.put("native_fog", ParityConfig.NATIVE_FOG);
        m.put("native_lightmap", ParityConfig.NATIVE_LIGHTMAP);
        m.put("native_breath_bar", ParityConfig.NATIVE_BREATH_BAR);
        m.put("native_block_sounds", ParityConfig.NATIVE_BLOCK_SOUNDS);
        m.put("native_baked_beds_signs", ParityConfig.NATIVE_BAKED_BEDS_SIGNS);
        m.put("native_graphics_options", ParityConfig.NATIVE_GRAPHICS_OPTIONS);
        m.put("native_debug_screen", ParityConfig.NATIVE_DEBUG_SCREEN);
        m.put("native_screens", ParityConfig.NATIVE_SCREENS);
        m.put("native_sound_engine", ParityConfig.NATIVE_SOUND_ENGINE);
        m.put("native_hand_animation", ParityConfig.NATIVE_HAND_ANIMATION);
        m.put("native_block_entity_renderers", ParityConfig.NATIVE_BLOCK_ENTITY_RENDERERS);
        m.put("native_mipmaps", ParityConfig.NATIVE_MIPMAPS);
        return m;
    }

    @SubscribeEvent
    public static void addPacks(AddPackFindersEvent event) {
        if (event.getPackType() != PackType.CLIENT_RESOURCES) {
            return;
        }
        var file = ModList.get().getModFileById("vbparity").getFile();
        packs().forEach((name, on) -> {
            if (on.get() && Files.exists(file.findResource("resourcepacks", name, "pack.mcmeta"))) {
                event.addPackFinders(ResourceLocation.fromNamespaceAndPath("vbparity", "resourcepacks/" + name), PackType.CLIENT_RESOURCES,
                    Component.literal("VB Parity: " + name), PackSource.BUILT_IN, true, Pack.Position.TOP);
            }
        });
    }
}
