package com.coolfreeze23.vbparity.vworld;

import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.AddPackFindersEvent;

/**
 * Built-in data packs for the native files that replace vanilla 1.21.1 files (templates, pools, enchantments, tags,
 * recipes, advancements). Each is shipped at {@code resourcepacks/world_<switch>} and added (always on, on top) only
 * while its switch is on, so with the switch off the 1.21.1 file underneath applies unchanged. Packs are chosen when a
 * world loads.
 */
@EventBusSubscriber(modid = "vbparity", bus = EventBusSubscriber.Bus.MOD)
public final class WorldPacks {
    /** Switch names that have a data pack, in pack order. */
    public static final List<String> PACKS = List.of(
        "native_trial_chambers", "native_structure_templates", "native_horse_carrots",
        "native_large_dripstone", "native_stronghold_bias", "native_power_frost_walker", "native_damage_types",
        "native_stonecutting", "native_recipe_book", "native_lodestone_advancement");

    private WorldPacks() {
    }

    /** The packs that would be added now (for tests and logs). */
    public static List<String> active() {
        return PACKS.stream().filter(WorldSwitches::on).toList();
    }

    @SubscribeEvent
    public static void onAddPackFinders(AddPackFindersEvent event) {
        if (event.getPackType() != PackType.SERVER_DATA) {
            return;
        }
        for (String name : active()) {
            event.addPackFinders(ResourceLocation.fromNamespaceAndPath("vbparity", "resourcepacks/world_" + name), PackType.SERVER_DATA,
                Component.literal("VanillaBackport Parity: " + name), PackSource.BUILT_IN, true, Pack.Position.TOP);
        }
    }
}
