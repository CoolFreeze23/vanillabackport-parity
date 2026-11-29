package com.coolfreeze23.vbparity.vworld;

import com.coolfreeze23.vbparity.data.mixin.LootPoolAccessor;
import com.coolfreeze23.vbparity.data.mixin.LootTableAccessor;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.JsonOps;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.resources.RegistryOps;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootPoolEntries;
import net.minecraft.world.level.storage.loot.entries.LootPoolEntryContainer;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.LootTableLoadEvent;
import org.slf4j.Logger;

/**
 * WORLD-03 and WORLD-17, as single-entry edits on whatever is loaded (VB's and other mods' entries stay):
 * <ul>
 *   <li>the saddle entry of five structure chests becomes native leather (same place and weight, count 1-5), while VB's
 *   saddle recipe makes saddles craftable;</li>
 *   <li>the name tag entries of the ancient city and woodland mansion chests go, while the name tag recipe is on;</li>
 *   <li>the six mob-head block tables copy {@code minecraft:custom_name} from the block entity.</li>
 * </ul>
 */
@EventBusSubscriber(modid = "vbparity")
public final class WorldLoot {
    private static final Logger LOGGER = LogUtils.getLogger();
    static final Set<String> SADDLE_TABLES = Set.of("minecraft:chests/ancient_city", "minecraft:chests/desert_pyramid",
        "minecraft:chests/jungle_temple", "minecraft:chests/simple_dungeon", "minecraft:chests/stronghold_corridor");
    static final Set<String> NAME_TAG_TABLES = Set.of("minecraft:chests/ancient_city", "minecraft:chests/woodland_mansion");
    static final Set<String> HEAD_TABLES = Set.of("minecraft:blocks/creeper_head", "minecraft:blocks/dragon_head", "minecraft:blocks/piglin_head",
        "minecraft:blocks/skeleton_skull", "minecraft:blocks/wither_skeleton_skull", "minecraft:blocks/zombie_head");

    private WorldLoot() {
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onLoad(LootTableLoadEvent event) {
        DynamicOps<JsonElement> ops = event.getRegistries() != null
            ? RegistryOps.create(JsonOps.INSTANCE, event.getRegistries()) : JsonOps.INSTANCE;
        apply(event.getName().toString(), event.getTable(), ops);
    }

    /**
     * The edits, applied to a loaded table. The chest edits are read when the loot loads (like a data file, so the pool
     * has exactly the native entries); the head function carries a runtime condition.
     */
    public static void apply(String id, LootTable table, DynamicOps<JsonElement> ops) {
        boolean saddles = SADDLE_TABLES.contains(id) && WorldSwitches.on("native_chest_loot_saddle");
        boolean nameTags = NAME_TAG_TABLES.contains(id) && WorldSwitches.on("native_chest_loot_name_tag");
        boolean heads = HEAD_TABLES.contains(id);
        if (!saddles && !nameTags && !heads) {
            return;
        }
        for (LootPool pool : ((LootTableAccessor) table).vbparity$data$getPools()) {
            LootPoolAccessor pa = (LootPoolAccessor) pool;
            List<LootPoolEntryContainer> entries = new ArrayList<>(pa.vbparity$data$getEntries());
            boolean changed = false;
            for (int i = 0; i < entries.size(); i++) {
                JsonObject json;
                try {
                    json = LootPoolEntries.CODEC.encodeStart(ops, entries.get(i)).getOrThrow().getAsJsonObject();
                } catch (RuntimeException e) {
                    continue;
                }
                if (!"minecraft:item".equals(json.get("type").getAsString())) {
                    continue;
                }
                String name = json.has("name") ? json.get("name").getAsString() : "";
                if (saddles && name.equals("minecraft:saddle")) {
                    // native: leather at the saddle's place and weight, count 1-5 (the saddle's own functions go)
                    JsonObject leather = JsonParser.parseString("{\"type\":\"minecraft:item\",\"name\":\"minecraft:leather\",\"functions\":"
                        + "[{\"function\":\"minecraft:set_count\",\"count\":{\"type\":\"minecraft:uniform\",\"min\":1.0,\"max\":5.0}}]}").getAsJsonObject();
                    if (json.has("weight")) {
                        leather.add("weight", json.get("weight"));
                    }
                    if (json.has("conditions")) {
                        leather.add("conditions", json.get("conditions"));
                    }
                    entries.set(i, decode(ops, leather));
                    changed = true;
                } else if (nameTags && name.equals("minecraft:name_tag")) {
                    entries.remove(i--);
                    changed = true;
                } else if (heads && i == 0 && !json.toString().contains("native_skull_names")) {
                    JsonArray functions = json.has("functions") ? json.getAsJsonArray("functions") : new JsonArray();
                    functions.add(JsonParser.parseString("{\"function\":\"minecraft:copy_components\",\"source\":\"block_entity\","
                        + "\"include\":[\"minecraft:custom_name\"],\"conditions\":[{\"condition\":\"vbparity:world_switch\",\"switch\":\"native_skull_names\"}]}"));
                    json.add("functions", functions);
                    entries.set(i, decode(ops, json));
                    changed = true;
                }
            }
            if (changed) {
                pa.vbparity$data$setEntries(List.copyOf(entries));
                LOGGER.debug("vbparity: native entries in {}", id);
            }
        }
    }

    private static LootPoolEntryContainer decode(DynamicOps<JsonElement> ops, JsonObject json) {
        return LootPoolEntries.CODEC.parse(ops, json).getOrThrow();
    }

    /** Exposed for tests. */
    static Map<String, Set<String>> tables() {
        return Map.of("saddle", SADDLE_TABLES, "name_tag", NAME_TAG_TABLES, "heads", HEAD_TABLES);
    }
}
