package com.coolfreeze23.vbparity.sweep.sys;

import com.coolfreeze23.vbparity.VBParity;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Registry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.nbt.TagParser;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.trialspawner.TrialSpawnerConfig;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.DataPackRegistryEvent;
import org.jetbrains.annotations.Nullable;

/**
 * SYS-32 trial-spawner registry configs:
 * <ul>
 * <li>the native {@code minecraft:trial_spawner} datapack registry (26.2 {@code Registries.TRIAL_SPAWNER_CONFIG}, files
 * {@code data/<ns>/trial_spawner/**.json}; the 28 native entries are shipped);</li>
 * <li>the native {@code TrialSpawnerConfigInRegistryFix} table, which maps the vanilla trial chamber configs (as the 1.21.1
 * templates and saves hold them) to their registry ids, so generated chambers follow the registry as natively;</li>
 * <li>id resolution on block-entity load (a string {@code normal_config}/{@code ominous_config}, the table, or the ids the
 * add-on saved beside the 1.21.1 inline configs).</li>
 * </ul>
 */
@EventBusSubscriber(modid = VBParity.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public final class TrialSpawnerConfigs {
    public static final ResourceKey<Registry<TrialSpawnerConfig>> REGISTRY =
            ResourceKey.createRegistryKey(ResourceLocation.withDefaultNamespace("trial_spawner"));
    /** Where the add-on keeps the registry ids next to the 1.21.1 inline configs (so the save stays readable by 1.21.1). */
    public static final String IDS_KEY = "vbparity_config_ids";

    private record ConfigPair(CompoundTag normal, CompoundTag ominous) {
    }

    private static final Map<ConfigPair, ResourceLocation> CONFIGS_TO_KEY = new HashMap<>();

    private TrialSpawnerConfigs() {
    }

    public static boolean on() {
        return ParityConfig.on(ParityConfig.NATIVE_TRIAL_SPAWNER_CONFIGS);
    }

    @SubscribeEvent
    public static void newRegistries(DataPackRegistryEvent.NewRegistry event) {
        event.dataPackRegistry(REGISTRY, TrialSpawnerConfig.CODEC);
    }

    /**
     * The registry ids a trial spawner tag names, as [normal, ominous] (an entry is null when that side is inline), or
     * null when it names none.
     */
    @Nullable
    public static ResourceLocation[] idsIn(CompoundTag tag) {
        Tag normal = tag.get("normal_config");
        Tag ominous = tag.get("ominous_config");
        boolean normalId = normal != null && normal.getId() == Tag.TAG_STRING;
        boolean ominousId = ominous != null && ominous.getId() == Tag.TAG_STRING;
        if (normalId || ominousId) {
            return new ResourceLocation[] {normalId ? ResourceLocation.tryParse(normal.getAsString()) : null,
                ominousId ? ResourceLocation.tryParse(ominous.getAsString()) : null};
        }
        if (normal instanceof CompoundTag n && ominous instanceof CompoundTag o) {
            if (tag.contains(IDS_KEY, Tag.TAG_COMPOUND)) {
                CompoundTag ids = tag.getCompound(IDS_KEY);
                ResourceLocation ni = ResourceLocation.tryParse(ids.getString("normal"));
                ResourceLocation oi = ResourceLocation.tryParse(ids.getString("ominous"));
                if (ni != null && oi != null) {
                    return new ResourceLocation[] {ni, oi};
                }
            }
            // native TrialSpawnerConfigInRegistryFix: vanilla chamber configs become registry references
            ResourceLocation base = CONFIGS_TO_KEY.get(new ConfigPair(n, o));
            if (base != null) {
                return new ResourceLocation[] {base.withSuffix("/normal"), base.withSuffix("/ominous")};
            }
        }
        return null;
    }

    public static Optional<TrialSpawnerConfig> lookup(HolderLookup.Provider registries, @Nullable ResourceLocation id) {
        if (id == null) {
            return Optional.empty();
        }
        return registries.lookup(REGISTRY).flatMap(l -> l.get(ResourceKey.create(REGISTRY, id))).map(h -> h.value());
    }

    private static void register(String location, String normalNbt, String ominousNbt) {
        CompoundTag normalTag = parse(normalNbt);
        CompoundTag ominousTag = parse(ominousNbt);
        CompoundTag merged = normalTag.copy().merge(ominousTag);
        CompoundTag mergedNoDefaults = removeDefaults(merged.copy());
        ResourceLocation id = ResourceLocation.withDefaultNamespace(location);
        CONFIGS_TO_KEY.put(new ConfigPair(normalTag, ominousTag), id);
        CONFIGS_TO_KEY.put(new ConfigPair(normalTag, merged), id);
        CONFIGS_TO_KEY.put(new ConfigPair(normalTag, mergedNoDefaults), id);
    }

    private static CompoundTag parse(String nbt) {
        try {
            return TagParser.parseTag(nbt);
        } catch (CommandSyntaxException e) {
            throw new IllegalArgumentException("Failed to parse Trial Spawner NBT config: " + nbt, e);
        }
    }

    private static CompoundTag removeDefaults(CompoundTag tag) {
        if (tag.getInt("spawn_range") == 4) {
            tag.remove("spawn_range");
        }
        if (tag.getFloat("total_mobs") == 6.0F) {
            tag.remove("total_mobs");
        }
        if (tag.getFloat("simultaneous_mobs") == 2.0F) {
            tag.remove("simultaneous_mobs");
        }
        if (tag.getFloat("total_mobs_added_per_player") == 2.0F) {
            tag.remove("total_mobs_added_per_player");
        }
        if (tag.getFloat("simultaneous_mobs_added_per_player") == 1.0F) {
            tag.remove("simultaneous_mobs_added_per_player");
        }
        if (tag.getInt("ticks_between_spawn") == 40) {
            tag.remove("ticks_between_spawn");
        }
        return tag;
    }

    static {
        register("trial_chamber/breeze",
            "{simultaneous_mobs: 1.0f, simultaneous_mobs_added_per_player: 0.5f, spawn_potentials: [{data: {entity: {id: \"minecraft:breeze\"}}, weight: 1}], ticks_between_spawn: 20, total_mobs: 2.0f, total_mobs_added_per_player: 1.0f}",
            "{loot_tables_to_eject: [{data: \"minecraft:spawners/ominous/trial_chamber/key\", weight: 3}, {data: \"minecraft:spawners/ominous/trial_chamber/consumables\", weight: 7}], simultaneous_mobs: 2.0f, total_mobs: 4.0f}");
        register("trial_chamber/melee/husk",
            "{simultaneous_mobs: 3.0f, simultaneous_mobs_added_per_player: 0.5f, spawn_potentials: [{data: {entity: {id: \"minecraft:husk\"}}, weight: 1}], ticks_between_spawn: 20}",
            "{loot_tables_to_eject: [{data: \"minecraft:spawners/ominous/trial_chamber/key\", weight: 3}, {data: \"minecraft:spawners/ominous/trial_chamber/consumables\", weight: 7}], spawn_potentials: [{data: {entity: {id: \"minecraft:husk\"}, equipment: {loot_table: \"minecraft:equipment/trial_chamber_melee\", slot_drop_chances: 0.0f}}, weight: 1}]}");
        register("trial_chamber/melee/spider",
            "{simultaneous_mobs: 3.0f, simultaneous_mobs_added_per_player: 0.5f, spawn_potentials: [{data: {entity: {id: \"minecraft:spider\"}}, weight: 1}], ticks_between_spawn: 20}",
            "{loot_tables_to_eject: [{data: \"minecraft:spawners/ominous/trial_chamber/key\", weight: 3}, {data: \"minecraft:spawners/ominous/trial_chamber/consumables\", weight: 7}],simultaneous_mobs: 4.0f, total_mobs: 12.0f}");
        register("trial_chamber/melee/zombie",
            "{simultaneous_mobs: 3.0f, simultaneous_mobs_added_per_player: 0.5f, spawn_potentials: [{data: {entity: {id: \"minecraft:zombie\"}}, weight: 1}], ticks_between_spawn: 20}",
            "{loot_tables_to_eject: [{data: \"minecraft:spawners/ominous/trial_chamber/key\", weight: 3}, {data: \"minecraft:spawners/ominous/trial_chamber/consumables\", weight: 7}],spawn_potentials: [{data: {entity: {id: \"minecraft:zombie\"}, equipment: {loot_table: \"minecraft:equipment/trial_chamber_melee\", slot_drop_chances: 0.0f}}, weight: 1}]}");
        register("trial_chamber/ranged/poison_skeleton",
            "{simultaneous_mobs: 3.0f, simultaneous_mobs_added_per_player: 0.5f, spawn_potentials: [{data: {entity: {id: \"minecraft:bogged\"}}, weight: 1}], ticks_between_spawn: 20}",
            "{loot_tables_to_eject: [{data: \"minecraft:spawners/ominous/trial_chamber/key\", weight: 3}, {data: \"minecraft:spawners/ominous/trial_chamber/consumables\", weight: 7}],spawn_potentials: [{data: {entity: {id: \"minecraft:bogged\"}, equipment: {loot_table: \"minecraft:equipment/trial_chamber_ranged\", slot_drop_chances: 0.0f}}, weight: 1}]}");
        register("trial_chamber/ranged/skeleton",
            "{simultaneous_mobs: 3.0f, simultaneous_mobs_added_per_player: 0.5f, spawn_potentials: [{data: {entity: {id: \"minecraft:skeleton\"}}, weight: 1}], ticks_between_spawn: 20}",
            "{loot_tables_to_eject: [{data: \"minecraft:spawners/ominous/trial_chamber/key\", weight: 3}, {data: \"minecraft:spawners/ominous/trial_chamber/consumables\", weight: 7}], spawn_potentials: [{data: {entity: {id: \"minecraft:skeleton\"}, equipment: {loot_table: \"minecraft:equipment/trial_chamber_ranged\", slot_drop_chances: 0.0f}}, weight: 1}]}");
        register("trial_chamber/ranged/stray",
            "{simultaneous_mobs: 3.0f, simultaneous_mobs_added_per_player: 0.5f, spawn_potentials: [{data: {entity: {id: \"minecraft:stray\"}}, weight: 1}], ticks_between_spawn: 20}",
            "{loot_tables_to_eject: [{data: \"minecraft:spawners/ominous/trial_chamber/key\", weight: 3}, {data: \"minecraft:spawners/ominous/trial_chamber/consumables\", weight: 7}], spawn_potentials: [{data: {entity: {id: \"minecraft:stray\"}, equipment: {loot_table: \"minecraft:equipment/trial_chamber_ranged\", slot_drop_chances: 0.0f}}, weight: 1}]}");
        register("trial_chamber/slow_ranged/poison_skeleton",
            "{simultaneous_mobs: 4.0f, simultaneous_mobs_added_per_player: 2.0f, spawn_potentials: [{data: {entity: {id: \"minecraft:bogged\"}}, weight: 1}], ticks_between_spawn: 160}",
            "{loot_tables_to_eject: [{data: \"minecraft:spawners/ominous/trial_chamber/key\", weight: 3}, {data: \"minecraft:spawners/ominous/trial_chamber/consumables\", weight: 7}], spawn_potentials: [{data: {entity: {id: \"minecraft:bogged\"}, equipment: {loot_table: \"minecraft:equipment/trial_chamber_ranged\", slot_drop_chances: 0.0f}}, weight: 1}]}");
        register("trial_chamber/slow_ranged/skeleton",
            "{simultaneous_mobs: 4.0f, simultaneous_mobs_added_per_player: 2.0f, spawn_potentials: [{data: {entity: {id: \"minecraft:skeleton\"}}, weight: 1}], ticks_between_spawn: 160}",
            "{loot_tables_to_eject: [{data: \"minecraft:spawners/ominous/trial_chamber/key\", weight: 3}, {data: \"minecraft:spawners/ominous/trial_chamber/consumables\", weight: 7}], spawn_potentials: [{data: {entity: {id: \"minecraft:skeleton\"}, equipment: {loot_table: \"minecraft:equipment/trial_chamber_ranged\", slot_drop_chances: 0.0f}}, weight: 1}]}");
        register("trial_chamber/slow_ranged/stray",
            "{simultaneous_mobs: 4.0f, simultaneous_mobs_added_per_player: 2.0f, spawn_potentials: [{data: {entity: {id: \"minecraft:stray\"}}, weight: 1}], ticks_between_spawn: 160}",
            "{loot_tables_to_eject: [{data: \"minecraft:spawners/ominous/trial_chamber/key\", weight: 3}, {data: \"minecraft:spawners/ominous/trial_chamber/consumables\", weight: 7}],spawn_potentials: [{data: {entity: {id: \"minecraft:stray\"}, equipment: {loot_table: \"minecraft:equipment/trial_chamber_ranged\", slot_drop_chances: 0.0f}}, weight: 1}]}");
        register("trial_chamber/small_melee/baby_zombie",
            "{simultaneous_mobs: 2.0f, simultaneous_mobs_added_per_player: 0.5f, spawn_potentials: [{data: {entity: {IsBaby: 1b, id: \"minecraft:zombie\"}}, weight: 1}], ticks_between_spawn: 20}",
            "{loot_tables_to_eject: [{data: \"minecraft:spawners/ominous/trial_chamber/key\", weight: 3}, {data: \"minecraft:spawners/ominous/trial_chamber/consumables\", weight: 7}], spawn_potentials: [{data: {entity: {IsBaby: 1b, id: \"minecraft:zombie\"}, equipment: {loot_table: \"minecraft:equipment/trial_chamber_melee\", slot_drop_chances: 0.0f}}, weight: 1}]}");
        register("trial_chamber/small_melee/cave_spider",
            "{simultaneous_mobs: 3.0f, simultaneous_mobs_added_per_player: 0.5f, spawn_potentials: [{data: {entity: {id: \"minecraft:cave_spider\"}}, weight: 1}], ticks_between_spawn: 20}",
            "{loot_tables_to_eject: [{data: \"minecraft:spawners/ominous/trial_chamber/key\", weight: 3}, {data: \"minecraft:spawners/ominous/trial_chamber/consumables\", weight: 7}], simultaneous_mobs: 4.0f, total_mobs: 12.0f}");
        register("trial_chamber/small_melee/silverfish",
            "{simultaneous_mobs: 3.0f, simultaneous_mobs_added_per_player: 0.5f, spawn_potentials: [{data: {entity: {id: \"minecraft:silverfish\"}}, weight: 1}], ticks_between_spawn: 20}",
            "{loot_tables_to_eject: [{data: \"minecraft:spawners/ominous/trial_chamber/key\", weight: 3}, {data: \"minecraft:spawners/ominous/trial_chamber/consumables\", weight: 7}], simultaneous_mobs: 4.0f, total_mobs: 12.0f}");
        register("trial_chamber/small_melee/slime",
            "{simultaneous_mobs: 3.0f, simultaneous_mobs_added_per_player: 0.5f, spawn_potentials: [{data: {entity: {Size: 1, id: \"minecraft:slime\"}}, weight: 3}, {data: {entity: {Size: 2, id: \"minecraft:slime\"}}, weight: 1}], ticks_between_spawn: 20}",
            "{loot_tables_to_eject: [{data: \"minecraft:spawners/ominous/trial_chamber/key\", weight: 3}, {data: \"minecraft:spawners/ominous/trial_chamber/consumables\", weight: 7}], simultaneous_mobs: 4.0f, total_mobs: 12.0f}");
    }
}
