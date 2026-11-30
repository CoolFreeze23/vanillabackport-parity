package com.coolfreeze23.vbparity.sweep.sys;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.systems.entity.NativeEntityTypes;
import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import org.jetbrains.annotations.Nullable;

/**
 * Compatibility for code written against the 1.21.1 shared entity types after SYS-30 split them (per-wood boats and chest
 * boats, {@code splash_potion} / {@code lingering_potion}, VB's {@code custom_boat} / {@code custom_chest_boat}).
 * <p>
 * What keeps working for other mods: {@code instanceof Boat / ChestBoat / ThrownPotion}; the {@code #minecraft:boat} and
 * {@code #c:boats} tags; entity lookups by type ({@code level.getEntities(EntityType.BOAT, box, filter)}, which go
 * through {@code EntityType.tryCast}, as do {@code @e[type=minecraft:boat]} selectors); entity-type predicates in
 * advancements, loot tables and datapacks that name the old ids. What cannot be kept: a direct identity compare
 * ({@code entity.getType() == EntityType.BOAT}) or a lookup keyed by the old type object ({@code Map.get(EntityType.BOAT)}),
 * because the entity's type really is the per-wood one, as natively. Turning {@code native_entity_types} off brings the
 * old shared types back entirely.
 */
public final class BoatTypeCompat {
    private static volatile Map<EntityType<?>, EntityType<?>> legacy;

    private BoatTypeCompat() {
    }

    public static boolean on() {
        return ParityConfig.on(ParityConfig.NATIVE_BOAT_TYPE_COMPAT);
    }

    /** The 1.21.1 shared type a per-wood native type was split from, or null. */
    @Nullable
    public static EntityType<?> legacyOf(EntityType<?> type) {
        Map<EntityType<?>, EntityType<?>> map = legacy;
        if (map == null) {
            map = build();
            legacy = map;
        }
        return map.get(type);
    }

    private static Map<EntityType<?>, EntityType<?>> build() {
        Map<EntityType<?>, EntityType<?>> map = new IdentityHashMap<>();
        NativeEntityTypes.boatTypes().values().forEach(t -> map.put(t, EntityType.BOAT));
        NativeEntityTypes.chestBoatTypes().values().forEach(t -> map.put(t, EntityType.CHEST_BOAT));
        EntityType<?> customBoat = BuiltInRegistries.ENTITY_TYPE.getOptional(ResourceLocation.withDefaultNamespace("custom_boat")).orElse(null);
        EntityType<?> customChest = BuiltInRegistries.ENTITY_TYPE.getOptional(ResourceLocation.withDefaultNamespace("custom_chest_boat")).orElse(null);
        if (customBoat != null) {
            NativeEntityTypes.customBoatTypes().values().forEach(t -> map.put(t, customBoat));
        }
        if (customChest != null) {
            NativeEntityTypes.customChestBoatTypes().values().forEach(t -> map.put(t, customChest));
        }
        if (NativeEntityTypes.SPLASH_POTION != null) {
            map.put(NativeEntityTypes.SPLASH_POTION, EntityType.POTION);
        }
        if (NativeEntityTypes.LINGERING_POTION != null) {
            map.put(NativeEntityTypes.LINGERING_POTION, EntityType.POTION);
        }
        return map;
    }
}
