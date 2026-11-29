package com.coolfreeze23.vbparity.village;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.ModifyDefaultComponentsEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

/**
 * Registrations for the native villager trades (loot functions, the sum number provider, item sub-predicates), the
 * {@code villager/variant} component and the Uncommon ominous bottle (PAS-RD-09).
 */
@EventBusSubscriber(modid = "vbparity", bus = EventBusSubscriber.Bus.MOD)
public final class VillageRegistry {
    private VillageRegistry() {
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath("vbparity", path);
    }

    @SubscribeEvent
    static void onRegister(RegisterEvent event) {
        event.register(Registries.LOOT_FUNCTION_TYPE, helper -> {
            helper.register(id("enchant_randomly"), VillageFunctions.ENCHANT_RANDOMLY);
            helper.register(id("set_random_dyes"), VillageFunctions.SET_RANDOM_DYES);
            helper.register(id("set_random_potion"), VillageFunctions.SET_RANDOM_POTION);
        });
        event.register(Registries.LOOT_NUMBER_PROVIDER_TYPE, helper -> helper.register(id("sum"), VillageFunctions.SUM));
        event.register(Registries.ITEM_SUB_PREDICATE_TYPE, helper -> {
            helper.register(id("map_id"), VillageFunctions.MAP_ID);
            helper.register(id("dyed_color"), VillageFunctions.DYED_COLOR);
        });
    }

    /** Vanilla-namespaced objects go last, and only when no other mod registered the same id. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    static void onRegisterLast(RegisterEvent event) {
        VillageData.registerComponent(event);
    }

    /**
     * PAS-RD-09: native ominous bottles are Uncommon. Default components are fixed at startup, so the switch is read then.
     * Only native_ominous_items gates the bottle; its alias native_ominous_banner is about the banner.
     */
    @SubscribeEvent
    static void onModifyDefaultComponents(ModifyDefaultComponentsEvent event) {
        if (ParityConfig.NATIVE_OMINOUS_ITEMS.get()) {
            event.modify(Items.OMINOUS_BOTTLE, b -> b.set(DataComponents.RARITY, Rarity.UNCOMMON));
        }
    }
}
