package com.coolfreeze23.vbparity.village;

import com.coolfreeze23.vbparity.data.mixin.LootPoolAccessor;
import com.coolfreeze23.vbparity.data.mixin.LootTableAccessor;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.JsonOps;
import java.io.Reader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootPoolEntries;
import net.minecraft.world.level.storage.loot.entries.LootPoolEntryContainer;
import org.slf4j.Logger;

/**
 * Native (26.2) chest loot of the {@code trade_rebalance} experiment. 1.21.1's experiment pack replaces five chest
 * tables; 26.2's pack replaces the same five with tables that differ: the ancient city has no name tag, the saddles
 * stay saddles (the native base tables trade them for leather, the experiment's don't), and VanillaBackport's entries
 * (copper horse armor, the Bounce disc) sit at their native places in the pools.
 *
 * <p>When the loot reloads, the tables whose winning file comes from the {@code trade_rebalance} pack are noted. After
 * every {@code LootTableLoadEvent} listener has run (VanillaBackport's additions, the add-on's base-table edits, other
 * mods), such a table is brought to the native layout ({@code data/vbparity/rebalance_chests/<name>.json}, the 26.2 files):
 * a native saddle comes back where an edit turned it into leather, entries native drops (the name tag) go, and the
 * entries native has are put in native order. Entries native does not know (other mods') stay, after them, in their
 * own order. Tables from any other pack are left alone.
 */
public final class RebalanceChestLoot {
    private static final Logger LOGGER = LogUtils.getLogger();
    static final Set<String> TABLES = Set.of("abandoned_mineshaft", "ancient_city", "desert_pyramid", "jungle_temple", "pillager_outpost");
    private static volatile Map<ResourceLocation, JsonObject> rebalanced = Map.of();

    private RebalanceChestLoot() {
    }

    static boolean isRebalancePack(String id) {
        return id.equals("trade_rebalance") || id.endsWith(":trade_rebalance") || id.endsWith("/trade_rebalance");
    }

    /** At the start of a loot reload: which of the five tables come from the trade_rebalance pack, with their native layout. */
    public static void beginReload(ResourceManager resources) {
        Map<ResourceLocation, JsonObject> found = new HashMap<>();
        for (String name : TABLES) {
            ResourceLocation file = ResourceLocation.withDefaultNamespace("loot_table/chests/" + name + ".json");
            Optional<Resource> top = resources.getResource(file);
            LOGGER.debug("vbparity: {} comes from pack {}", file, top.map(Resource::sourcePackId).orElse("-"));
            if (top.isEmpty() || !isRebalancePack(top.get().sourcePackId())) {
                continue;
            }
            Optional<Resource> layout = resources.getResource(ResourceLocation.fromNamespaceAndPath("vbparity", "rebalance_chests/" + name + ".json"));
            if (layout.isEmpty()) {
                continue;
            }
            try (Reader reader = layout.get().openAsReader()) {
                found.put(ResourceLocation.withDefaultNamespace("chests/" + name), JsonParser.parseReader(reader).getAsJsonObject());
            } catch (Exception e) {
                LOGGER.warn("Couldn't read the native trade_rebalance layout of {}", name, e);
            }
        }
        rebalanced = Map.copyOf(found);
    }

    /** Test hook: the tables of the last reload that came from the trade_rebalance pack. */
    public static Set<ResourceLocation> rebalancedTables() {
        return rebalanced.keySet();
    }

    @Nullable
    private static String itemName(JsonObject entry) {
        return entry.has("name") ? entry.get("name").getAsString() : entry.get("type").getAsString();
    }

    /** After the load event: the native layout for a trade_rebalance table. */
    public static LootTable apply(@Nullable HolderLookup.Provider registries, ResourceLocation id, @Nullable LootTable table) {
        JsonObject nativeTable = rebalanced.get(id);
        if (table == null || nativeTable == null || !ParityConfig.NATIVE_VILLAGER_TRADES.get()) {
            return table;
        }
        return applyLayout(registries, table, nativeTable);
    }

    /** Brings a loaded trade_rebalance table to the native layout {@code nativeTable} (a 26.2 table file). */
    public static LootTable applyLayout(@Nullable HolderLookup.Provider registries, LootTable table, JsonObject nativeTable) {
        DynamicOps<JsonElement> ops = registries != null ? RegistryOps.create(JsonOps.INSTANCE, registries) : JsonOps.INSTANCE;
        JsonArray nativePools = nativeTable.getAsJsonArray("pools");
        List<LootPool> pools = ((LootTableAccessor) table).vbparity$data$getPools();
        for (int p = 0; p < pools.size() && p < nativePools.size(); p++) {
            LootPoolAccessor pool = (LootPoolAccessor) pools.get(p);
            JsonArray nativeEntries = nativePools.get(p).getAsJsonObject().getAsJsonArray("entries");
            List<String> nativeNames = new ArrayList<>();
            for (JsonElement e : nativeEntries) {
                nativeNames.add(itemName(e.getAsJsonObject()));
            }
            List<LootPoolEntryContainer> loaded = new ArrayList<>(pool.vbparity$data$getEntries());
            List<String> names = new ArrayList<>();
            for (LootPoolEntryContainer entry : loaded) {
                String name;
                try {
                    name = itemName(LootPoolEntries.CODEC.encodeStart(ops, entry).getOrThrow().getAsJsonObject());
                } catch (RuntimeException ex) {
                    name = null;
                }
                names.add(name);
            }
            // A saddle native keeps, turned into leather by an edit of the base table: back to the native saddle entry.
            int saddle = nativeNames.indexOf("minecraft:saddle");
            if (saddle >= 0 && !names.contains("minecraft:saddle") && !nativeNames.contains("minecraft:leather")) {
                int leather = names.indexOf("minecraft:leather");
                if (leather >= 0) {
                    loaded.set(leather, LootPoolEntries.CODEC.parse(ops, nativeEntries.get(saddle)).getOrThrow());
                    names.set(leather, "minecraft:saddle");
                }
            }
            // The name tag native removed from the experiment's ancient city.
            for (int i = names.size() - 1; i >= 0; i--) {
                if ("minecraft:name_tag".equals(names.get(i)) && !nativeNames.contains("minecraft:name_tag")) {
                    loaded.remove(i);
                    names.remove(i);
                }
            }
            // Native order for the entries native has; the rest keep their order after them.
            List<LootPoolEntryContainer> ordered = new ArrayList<>();
            boolean[] used = new boolean[loaded.size()];
            for (String n : nativeNames) {
                for (int i = 0; i < loaded.size(); i++) {
                    if (!used[i] && n.equals(names.get(i))) {
                        used[i] = true;
                        ordered.add(loaded.get(i));
                        break;
                    }
                }
            }
            for (int i = 0; i < loaded.size(); i++) {
                if (!used[i]) {
                    ordered.add(loaded.get(i));
                }
            }
            pool.vbparity$data$setEntries(List.copyOf(ordered));
        }
        return table;
    }
}
