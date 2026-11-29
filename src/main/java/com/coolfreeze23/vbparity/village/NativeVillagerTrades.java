package com.coolfreeze23.vbparity.village;

import com.coolfreeze23.vbparity.VBParity;
import com.coolfreeze23.vbparity.etrade.ETradeRegistry;
import com.coolfreeze23.vbparity.etrade.trade.NativeTradeSet;
import com.coolfreeze23.vbparity.etrade.trade.NativeVillagerTrade;
import com.coolfreeze23.vbparity.etrade.trade.TradeFunctions;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerData;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.village.VillagerTradesEvent;

/**
 * PAS-VT-07: native (26.2) {@code Villager.updateTrades}. A villager of profession {@code <ns>:<path>} at level
 * {@code n} adds the trade set {@code <ns>:<path>/level_<n>} (data: {@code data/<ns>/vbparity/trade_set/...}); with the
 * {@code trade_rebalance} experiment on, armorers and librarians use {@code trade_rebalance/<path>/level_<n>} (the
 * native datapack only swaps those two professions' trade tags, so the random sequence stays the same). The set draws
 * without duplicates from its trade tag with the level's named random sequence ({@code minecraft:trade_set/...}).
 * A vanilla profession without a trade set offers nothing, as natively; other mods' professions without one keep their
 * 1.21.1 listings.
 *
 * <p>Other mods: listings that mods add through NeoForge's {@link VillagerTradesEvent} for a profession with a trade
 * set join the end of that level's pool and are drawn like the data trades (from the same random sequence). Vanilla's
 * own 1.21.1 listings are not added, because the data holds their native versions. Removing a vanilla listing in the
 * event has no effect on the native pools; datapacks change those through the trade tags.
 */
@EventBusSubscriber(modid = "vbparity", bus = EventBusSubscriber.Bus.GAME)
public final class NativeVillagerTrades {
    private static final Set<String> REBALANCED = Set.of("armorer", "librarian");
    private static Set<VillagerTrades.ItemListing> vanilla = Set.of();
    private static volatile Map<VillagerProfession, Int2ObjectMap<List<VillagerTrades.ItemListing>>> extras = Map.of();
    private static final Map<VillagerProfession, Int2ObjectMap<List<VillagerTrades.ItemListing>>> PENDING = new HashMap<>();

    private NativeVillagerTrades() {
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    static void onVillagerTradesFirst(VillagerTradesEvent event) {
        synchronized (PENDING) {
            Set<VillagerTrades.ItemListing> v = Collections.newSetFromMap(new IdentityHashMap<>());
            v.addAll(vanilla);
            for (List<VillagerTrades.ItemListing> listings : event.getTrades().values()) {
                v.addAll(listings);
            }
            vanilla = v;
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    static void onVillagerTradesLast(VillagerTradesEvent event) {
        synchronized (PENDING) {
            Int2ObjectMap<List<VillagerTrades.ItemListing>> foreign = new it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap<>();
            int n = 0;
            for (Int2ObjectMap.Entry<List<VillagerTrades.ItemListing>> e : event.getTrades().int2ObjectEntrySet()) {
                List<VillagerTrades.ItemListing> out = new ArrayList<>();
                for (VillagerTrades.ItemListing l : e.getValue()) {
                    if (!vanilla.contains(l)) {
                        out.add(l);
                    }
                }
                if (!out.isEmpty()) {
                    foreign.put(e.getIntKey(), List.copyOf(out));
                    n += out.size();
                }
            }
            Map<VillagerProfession, Int2ObjectMap<List<VillagerTrades.ItemListing>>> map = new HashMap<>(extras);
            if (foreign.isEmpty()) {
                map.remove(event.getType());
            } else {
                map.put(event.getType(), foreign);
                VBParity.LOG.info("Native villager trades: {} listings from other mods join the native {} pools", n,
                    BuiltInRegistries.VILLAGER_PROFESSION.getKey(event.getType()));
            }
            extras = Map.copyOf(map);
        }
    }

    /** Other mods' listings for a profession and level. */
    public static List<VillagerTrades.ItemListing> extras(VillagerProfession profession, int level) {
        Int2ObjectMap<List<VillagerTrades.ItemListing>> m = extras.get(profession);
        if (m == null) {
            return List.of();
        }
        List<VillagerTrades.ItemListing> l = m.get(level);
        return l == null ? List.of() : l;
    }

    /** Test hook: replaces the foreign listings of one profession and level. */
    public static void setExtras(VillagerProfession profession, int level, List<VillagerTrades.ItemListing> listings) {
        Map<VillagerProfession, Int2ObjectMap<List<VillagerTrades.ItemListing>>> map = new HashMap<>(extras);
        Int2ObjectMap<List<VillagerTrades.ItemListing>> m = new it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap<>();
        Int2ObjectMap<List<VillagerTrades.ItemListing>> old = map.get(profession);
        if (old != null) {
            m.putAll(old);
        }
        if (listings.isEmpty()) {
            m.remove(level);
        } else {
            m.put(level, List.copyOf(listings));
        }
        map.put(profession, m);
        extras = Map.copyOf(map);
    }

    /** The native trade set key of a profession and level (the experiment variant for armorers and librarians). */
    public static ResourceKey<NativeTradeSet> tradeSetKey(ServerLevel level, VillagerProfession profession, int villagerLevel) {
        ResourceLocation id = BuiltInRegistries.VILLAGER_PROFESSION.getKey(profession);
        String path = id.getPath() + "/level_" + villagerLevel;
        if (level.enabledFeatures().contains(FeatureFlags.TRADE_REBALANCE) && "minecraft".equals(id.getNamespace())
            && REBALANCED.contains(id.getPath())) {
            path = "trade_rebalance/" + path;
        }
        return ResourceKey.create(ETradeRegistry.TRADE_SET, ResourceLocation.fromNamespaceAndPath(id.getNamespace(), path));
    }

    public static Optional<NativeTradeSet> tradeSet(ServerLevel level, ResourceKey<NativeTradeSet> key) {
        return level.registryAccess().registry(ETradeRegistry.TRADE_SET).flatMap(r -> r.getOptional(key));
    }

    /**
     * Native {@code Villager.updateTrades}. Returns false when the profession has no trade set (1.21.1's listings are
     * used then).
     */
    public static boolean updateTrades(Villager villager, ServerLevel level) {
        VillagerData data = villager.getVillagerData();
        ResourceKey<NativeTradeSet> key = tradeSetKey(level, data.getProfession(), data.getLevel());
        Optional<NativeTradeSet> set = tradeSet(level, key);
        if (set.isEmpty()) {
            // Native: a vanilla profession without a trade set (none, nitwit, or removed by a datapack) gets nothing;
            // other mods' professions keep their 1.21.1 listings.
            return "minecraft".equals(key.location().getNamespace());
        }
        addOffersFromTradeSet(villager, level, villager.getOffers(), set.get(), extras(data.getProfession(), data.getLevel()));
        return true;
    }

    /** One drawable entry: a data trade or another mod's listing. */
    public interface Entry {
        @Nullable
        MerchantOffer getOffer(LootContext lootContext, AbstractVillager merchant);
    }

    record DataEntry(Holder<NativeVillagerTrade> trade) implements Entry {
        @Override
        public MerchantOffer getOffer(LootContext lootContext, AbstractVillager merchant) {
            return this.trade.value().getOffer(lootContext);
        }
    }

    record ListingEntry(VillagerTrades.ItemListing listing) implements Entry {
        @Override
        public MerchantOffer getOffer(LootContext lootContext, AbstractVillager merchant) {
            return this.listing.getOffer(merchant, lootContext.getRandom());
        }
    }

    public static List<Entry> pool(NativeTradeSet set, List<VillagerTrades.ItemListing> extras) {
        List<Entry> pool = new ArrayList<>();
        for (Holder<NativeVillagerTrade> holder : set.trades()) {
            pool.add(new DataEntry(holder));
        }
        for (VillagerTrades.ItemListing l : extras) {
            pool.add(new ListingEntry(l));
        }
        return pool;
    }

    /** Native {@code AbstractVillager.addOffersFromTradeSet} and {@code addOffersFromItemListings(WithoutDuplicates)}. */
    public static void addOffersFromTradeSet(AbstractVillager merchant, ServerLevel level, MerchantOffers offers, NativeTradeSet set,
                                             List<VillagerTrades.ItemListing> extras) {
        LootContext lootContext = new LootContext.Builder(new LootParams.Builder(level)
                .withParameter(LootContextParams.ORIGIN, merchant.position())
                .withParameter(LootContextParams.THIS_ENTITY, merchant)
                .withParameter(TradeFunctions.ADDITIONAL_COST_COMPONENT_ALLOWED, Unit.INSTANCE)
                .create(TradeFunctions.VILLAGER_TRADE))
            .create(set.randomSequence());
        int numberOfOffers = set.calculateNumberOfTrades(lootContext);
        List<Entry> potential = pool(set, extras);
        int found = 0;
        if (set.allowDuplicates()) {
            while (found < numberOfOffers && !potential.isEmpty()) {
                int roll = lootContext.getRandom().nextInt(potential.size());
                MerchantOffer offer = potential.get(roll).getOffer(lootContext, merchant);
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
                MerchantOffer offer = entry.getOffer(lootContext, merchant);
                if (offer != null) {
                    offers.add(offer);
                    found++;
                }
            }
        }
    }
}
