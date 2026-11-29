package com.coolfreeze23.vbparity.etrade;

import com.coolfreeze23.vbparity.etrade.golden.GoldenDandelion;
import com.coolfreeze23.vbparity.etrade.trade.NativeTradeSet;
import com.coolfreeze23.vbparity.etrade.trade.NativeVillagerTrade;
import com.coolfreeze23.vbparity.etrade.trade.TradeFunctions;
import com.mojang.serialization.Codec;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.registries.DataPackRegistryEvent;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.neoforged.neoforge.registries.RegisterEvent;

/**
 * Registrations for the native wandering trader offers (data-driven trades and trade sets, the loot functions 1.21.1
 * lacks, the additional trade cost component), the config condition, and the golden dandelion with its sounds and
 * particles.
 */
@EventBusSubscriber(modid = "vbparity", bus = EventBusSubscriber.Bus.MOD)
public final class ETradeRegistry {
    /** Native {@code minecraft:villager_trade}, under the add-on's name so no other mod's registry can clash with it. */
    public static final ResourceKey<Registry<NativeVillagerTrade>> VILLAGER_TRADE =
        ResourceKey.createRegistryKey(ResourceLocation.fromNamespaceAndPath("vbparity", "villager_trade"));
    /** Native {@code minecraft:trade_set}. */
    public static final ResourceKey<Registry<NativeTradeSet>> TRADE_SET =
        ResourceKey.createRegistryKey(ResourceLocation.fromNamespaceAndPath("vbparity", "trade_set"));

    /** Native {@code minecraft:additional_trade_cost}: set by enchant_with_levels on traded items, removed when the offer is made. */
    public static final DataComponentType<Integer> ADDITIONAL_TRADE_COST = DataComponentType.<Integer>builder()
        .persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT).build();

    private ETradeRegistry() {
    }

    @SubscribeEvent
    static void onNewDatapackRegistries(DataPackRegistryEvent.NewRegistry event) {
        event.dataPackRegistry(VILLAGER_TRADE, NativeVillagerTrade.CODEC);
        event.dataPackRegistry(TRADE_SET, NativeTradeSet.CODEC);
    }

    @SubscribeEvent
    static void onRegister(RegisterEvent event) {
        event.register(Registries.LOOT_FUNCTION_TYPE, helper -> TradeFunctions.register(helper::register));
        event.register(Registries.DATA_COMPONENT_TYPE,
            helper -> helper.register(ResourceLocation.fromNamespaceAndPath("vbparity", "additional_trade_cost"), ADDITIONAL_TRADE_COST));
        event.register(NeoForgeRegistries.Keys.CONDITION_CODECS,
            helper -> helper.register(ResourceLocation.fromNamespaceAndPath("vbparity", "parity_config"), ParityConfigCondition.CODEC));
    }

    /** Vanilla-namespaced objects go last, and only when no other mod registered the same id. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    static void onRegisterLast(RegisterEvent event) {
        GoldenDandelion.register(event);
    }

    @SubscribeEvent
    static void onCommonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(GoldenDandelion::commonSetup);
    }
}
