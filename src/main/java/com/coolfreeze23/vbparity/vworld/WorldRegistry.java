package com.coolfreeze23.vbparity.vworld;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.storage.loot.predicates.LootItemConditionType;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.neoforged.neoforge.registries.RegisterEvent;

/** World slice registrations: the world_switch loot condition, the world_config data condition and the vegetation biome modifier. */
@EventBusSubscriber(modid = "vbparity", bus = EventBusSubscriber.Bus.MOD)
public final class WorldRegistry {
    public static final LootItemConditionType LOOT_CONDITION = new LootItemConditionType(WorldLootCondition.CODEC);

    private WorldRegistry() {
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath("vbparity", path);
    }

    @SubscribeEvent
    static void onRegister(RegisterEvent event) {
        event.register(Registries.LOOT_CONDITION_TYPE, helper -> helper.register(id("world_switch"), LOOT_CONDITION));
        event.register(NeoForgeRegistries.Keys.CONDITION_CODECS, helper -> helper.register(id("world_config"), WorldDataCondition.CODEC));
        event.register(NeoForgeRegistries.Keys.BIOME_MODIFIER_SERIALIZERS,
            helper -> helper.register(id("native_vegetation_lists"), NativeVegetationLists.CODEC));
    }
}
