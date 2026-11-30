package com.coolfreeze23.vbparity.rdata;

import com.coolfreeze23.vbparity.VBParity;
import com.coolfreeze23.vbparity.etrade.trade.TradeFunctions;
import com.coolfreeze23.vbparity.village.VillageFunctions;
import com.coolfreeze23.vbparity.rdata.mixin.LootParamSetsNativeMixin;
import com.google.common.collect.BiMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.storage.loot.functions.LootItemFunctionType;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSet;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.providers.number.LootNumberProviderType;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

/**
 * DATA-L01 (a): the native loot type ids 1.21.1 lacks, under {@code minecraft:}, each only if no other mod holds it.
 * They reuse the add-on's line ports of the native classes ({@code vbparity:} ids from village / e-trade); a registry
 * entry needs its own type object, so these are new types over the same codecs. Also the native parameter sets
 * {@code minecraft:entity_interact} and {@code minecraft:villager_trade}.
 */
@EventBusSubscriber(modid = VBParity.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public final class NativeLootIds {
    public static final LootItemFunctionType<VillageFunctions.SetRandomDyes> SET_RANDOM_DYES = new LootItemFunctionType<>(VillageFunctions.SetRandomDyes.CODEC);
    public static final LootItemFunctionType<VillageFunctions.SetRandomPotion> SET_RANDOM_POTION = new LootItemFunctionType<>(VillageFunctions.SetRandomPotion.CODEC);
    public static final LootItemFunctionType<TradeFunctions.Discard> DISCARD = new LootItemFunctionType<>(TradeFunctions.Discard.CODEC);
    public static final LootNumberProviderType SUM = new LootNumberProviderType(VillageFunctions.Sum.CODEC);

    /** Native {@code LootContextParamSets.ENTITY_INTERACT}: target_entity and tool required, interacting_entity optional. */
    public static final LootContextParamSet ENTITY_INTERACT = LootContextParamSet.builder()
        .required(NativeLootFields.TARGET_ENTITY).optional(NativeLootFields.INTERACTING_ENTITY).required(LootContextParams.TOOL).build();

    /**
     * Native parameter-set ids {@code entity_interact} and {@code villager_trade}, so native tables naming them validate
     * against the native set (1.21.1 fell back to {@code generic}). Only when no other mod put the id first. Loot tables
     * load with the server's data, long after this.
     */
    @SubscribeEvent
    static void onCommonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            BiMap<ResourceLocation, LootContextParamSet> registry = LootParamSetsNativeMixin.vbp$registry();
            if (!registry.containsKey(mc("entity_interact")) && !registry.containsValue(ENTITY_INTERACT)) {
                registry.put(mc("entity_interact"), ENTITY_INTERACT);
            }
            if (!registry.containsKey(mc("villager_trade")) && !registry.containsValue(TradeFunctions.VILLAGER_TRADE)) {
                registry.put(mc("villager_trade"), TradeFunctions.VILLAGER_TRADE);
            }
        });
    }

    private NativeLootIds() {
    }

    private static ResourceLocation mc(String path) {
        return ResourceLocation.withDefaultNamespace(path);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    static void onRegister(RegisterEvent event) {
        event.register(Registries.LOOT_FUNCTION_TYPE, helper -> {
            if (!BuiltInRegistries.LOOT_FUNCTION_TYPE.containsKey(mc("set_random_dyes"))) {
                helper.register(mc("set_random_dyes"), SET_RANDOM_DYES);
            }
            if (!BuiltInRegistries.LOOT_FUNCTION_TYPE.containsKey(mc("set_random_potion"))) {
                helper.register(mc("set_random_potion"), SET_RANDOM_POTION);
            }
            if (!BuiltInRegistries.LOOT_FUNCTION_TYPE.containsKey(mc("discard"))) {
                helper.register(mc("discard"), DISCARD);
            }
        });
        event.register(Registries.LOOT_NUMBER_PROVIDER_TYPE, helper -> {
            if (!BuiltInRegistries.LOOT_NUMBER_PROVIDER_TYPE.containsKey(mc("sum"))) {
                helper.register(mc("sum"), SUM);
            }
        });
    }
}
