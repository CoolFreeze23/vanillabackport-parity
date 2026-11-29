package com.coolfreeze23.vbparity.etrade.trade;

import com.blackgear.vanillabackport.core.VanillaBackport;
import com.coolfreeze23.vbparity.VBParity;
import com.coolfreeze23.vbparity.etrade.ETradeRegistry;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.BooleanSupplier;
import javax.annotation.Nullable;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraft.world.entity.npc.WanderingTrader;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.village.WandererTradesEvent;

/**
 * AI-VAR-D1 / ED-1: the native (26.2) wandering trader offers. {@code WanderingTrader.updateTrades} adds the
 * {@code buying} (2), {@code uncommon} (2) and {@code common} (5) trade sets in that order; each set draws without
 * duplicates from its trade tag with the level's named random sequence ({@code minecraft:trade_set/wandering_trader/*}).
 * The trades and tags are data ({@code data/minecraft/vbparity/...}), copied from 26.2 with the Wilderness Bound
 * entries of 26.3-pre-1 at their native positions.
 *
 * <p>Other mods: listings that mods add through NeoForge's {@link WandererTradesEvent} keep working. Generic additions
 * join the end of the common pool and rare additions the end of the uncommon pool, and are drawn like the data trades
 * (from the same random sequence). Vanilla's 1.21.1 listings and VanillaBackport's/the add-on's own are not added,
 * because the data already holds their native versions. Removing a vanilla listing in the event has no effect on the
 * native pools; datapacks change those through the trade tags.
 */
@EventBusSubscriber(modid = "vbparity", bus = EventBusSubscriber.Bus.GAME)
public final class NativeWanderingTrades {
    public static final ResourceKey<NativeTradeSet> BUYING = key("wandering_trader/buying");
    public static final ResourceKey<NativeTradeSet> UNCOMMON = key("wandering_trader/uncommon");
    public static final ResourceKey<NativeTradeSet> COMMON = key("wandering_trader/common");

    /** Listings VanillaBackport and the add-on add through the event; their native versions are data. */
    private static final Set<VillagerTrades.ItemListing> COVERED = Collections.newSetFromMap(new IdentityHashMap<>());
    private static Set<VillagerTrades.ItemListing> vanilla = Set.of();
    private static volatile List<VillagerTrades.ItemListing> extraCommon = List.of();
    private static volatile List<VillagerTrades.ItemListing> extraUncommon = List.of();

    /** VB config gates of the VB trades (VB adds none of them while its switch is off). */
    private static final Map<ResourceLocation, BooleanSupplier> GATES = Map.ofEntries(
        gate("emerald_pale_oak_log", NativeWanderingTrades::pale), gate("emerald_open_eyeblossom", NativeWanderingTrades::pale),
        gate("emerald_pale_oak_sapling", NativeWanderingTrades::pale), gate("emerald_pale_hanging_moss", NativeWanderingTrades::pale),
        gate("emerald_pale_moss_block", NativeWanderingTrades::pale),
        gate("emerald_wildflowers", NativeWanderingTrades::spring), gate("emerald_dry_tall_grass", NativeWanderingTrades::spring),
        gate("emerald_firefly_bush", NativeWanderingTrades::spring),
        gate("emerald_sulfur_spike", () -> VanillaBackport.COMMON_CONFIG.doMerchantTradeChaosCubedContents.get()),
        gate("emerald_golden_dandelion", () -> ParityConfig.GOLDEN_DANDELION.get()));

    private NativeWanderingTrades() {
    }

    private static ResourceKey<NativeTradeSet> key(String path) {
        return ResourceKey.create(ETradeRegistry.TRADE_SET, ResourceLocation.withDefaultNamespace(path));
    }

    private static Map.Entry<ResourceLocation, BooleanSupplier> gate(String trade, BooleanSupplier on) {
        return Map.entry(ResourceLocation.withDefaultNamespace("wandering_trader/" + trade), on);
    }

    private static boolean pale() {
        return VanillaBackport.COMMON_CONFIG.doMerchantTradeTheGardenAwakensContents.get();
    }

    private static boolean spring() {
        return VanillaBackport.COMMON_CONFIG.doMerchantTradeSpringToLifeContents.get();
    }

    /** Called for every listing VB or the add-on hands to the wandering trader event. */
    public static void markCovered(VillagerTrades.ItemListing... listings) {
        synchronized (COVERED) {
            Collections.addAll(COVERED, listings);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    static void onWandererTradesFirst(WandererTradesEvent event) {
        Set<VillagerTrades.ItemListing> v = Collections.newSetFromMap(new IdentityHashMap<>());
        v.addAll(event.getGenericTrades());
        v.addAll(event.getRareTrades());
        vanilla = v;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    static void onWandererTradesLast(WandererTradesEvent event) {
        extraCommon = foreign(event.getGenericTrades());
        extraUncommon = foreign(event.getRareTrades());
        if (!extraCommon.isEmpty() || !extraUncommon.isEmpty()) {
            VBParity.LOG.info("Native wandering trader: {} common and {} uncommon listings from other mods join the native pools",
                extraCommon.size(), extraUncommon.size());
        }
    }

    private static List<VillagerTrades.ItemListing> foreign(List<VillagerTrades.ItemListing> listings) {
        List<VillagerTrades.ItemListing> out = new ArrayList<>();
        synchronized (COVERED) {
            for (VillagerTrades.ItemListing l : listings) {
                if (!vanilla.contains(l) && !COVERED.contains(l)) {
                    out.add(l);
                }
            }
        }
        return List.copyOf(out);
    }

    public static List<VillagerTrades.ItemListing> extraCommon() {
        return extraCommon;
    }

    public static List<VillagerTrades.ItemListing> extraUncommon() {
        return extraUncommon;
    }

    /** Test hook: replaces the foreign listings. */
    public static void setExtras(List<VillagerTrades.ItemListing> common, List<VillagerTrades.ItemListing> uncommon) {
        extraCommon = List.copyOf(common);
        extraUncommon = List.copyOf(uncommon);
    }

    /** Native {@code WanderingTrader.updateTrades}. */
    public static void updateTrades(WanderingTrader trader, ServerLevel level) {
        MerchantOffers offers = trader.getOffers();
        addOffersFromTradeSet(trader, level, offers, BUYING, List.of());
        addOffersFromTradeSet(trader, level, offers, UNCOMMON, extraUncommon);
        addOffersFromTradeSet(trader, level, offers, COMMON, extraCommon);
    }

    /** One drawable entry: a data trade or another mod's listing. */
    public interface Entry {
        @Nullable
        MerchantOffer getOffer(LootContext lootContext, WanderingTrader trader);
    }

    record DataEntry(Holder<NativeVillagerTrade> trade) implements Entry {
        @Override
        public MerchantOffer getOffer(LootContext lootContext, WanderingTrader trader) {
            return this.trade.value().getOffer(lootContext);
        }
    }

    record ListingEntry(VillagerTrades.ItemListing listing) implements Entry {
        @Override
        public MerchantOffer getOffer(LootContext lootContext, WanderingTrader trader) {
            return this.listing.getOffer(trader, lootContext.getRandom());
        }
    }

    /** The pool of a trade set as the trader draws from it (data trades in tag order, then other mods' listings). */
    public static List<Entry> pool(NativeTradeSet set, List<VillagerTrades.ItemListing> extras) {
        List<Entry> pool = new ArrayList<>();
        for (Holder<NativeVillagerTrade> holder : set.trades()) {
            BooleanSupplier gate = holder.unwrapKey().map(k -> GATES.get(k.location())).orElse(null);
            if (gate == null || gate.getAsBoolean()) {
                pool.add(new DataEntry(holder));
            }
        }
        for (VillagerTrades.ItemListing l : extras) {
            pool.add(new ListingEntry(l));
        }
        return pool;
    }

    public static Optional<NativeTradeSet> tradeSet(ServerLevel level, ResourceKey<NativeTradeSet> key) {
        return level.registryAccess().registry(ETradeRegistry.TRADE_SET).flatMap(r -> r.getOptional(key));
    }

    /** Native {@code AbstractVillager.addOffersFromTradeSet} and {@code addOffersFromItemListings(WithoutDuplicates)}. */
    static void addOffersFromTradeSet(WanderingTrader trader, ServerLevel level, MerchantOffers offers, ResourceKey<NativeTradeSet> key,
                                      List<VillagerTrades.ItemListing> extras) {
        Optional<NativeTradeSet> setOpt = tradeSet(level, key);
        if (setOpt.isEmpty()) {
            VBParity.LOG.debug("Missing expected trade set {}", key);
            return;
        }
        NativeTradeSet set = setOpt.get();
        LootContext lootContext = new LootContext.Builder(new LootParams.Builder(level)
                .withParameter(LootContextParams.ORIGIN, trader.position())
                .withParameter(LootContextParams.THIS_ENTITY, trader)
                .withParameter(TradeFunctions.ADDITIONAL_COST_COMPONENT_ALLOWED, Unit.INSTANCE)
                .create(TradeFunctions.VILLAGER_TRADE))
            .create(set.randomSequence());
        int numberOfOffers = set.calculateNumberOfTrades(lootContext);
        List<Entry> potential = pool(set, extras);
        int found = 0;
        if (set.allowDuplicates()) {
            while (found < numberOfOffers && !potential.isEmpty()) {
                int roll = lootContext.getRandom().nextInt(potential.size());
                MerchantOffer offer = potential.get(roll).getOffer(lootContext, trader);
                if (offer == null) {
                    potential.remove(roll);
                } else {
                    offers.add(offer);
                    found++;
                }
            }
        } else {
            while (found < numberOfOffers && !potential.isEmpty()) {
                Entry entry = potential.remove(lootContext.getRandom().nextInt(potential.size()));
                MerchantOffer offer = entry.getOffer(lootContext, trader);
                if (offer != null) {
                    offers.add(offer);
                    found++;
                }
            }
        }
    }
}
