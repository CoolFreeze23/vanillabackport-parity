package com.coolfreeze23.vbparity.systems.component;

import com.coolfreeze23.vbparity.VBParity;
import com.coolfreeze23.vbparity.systems.component.type.VariantComponents;
import com.google.common.collect.MapMaker;
import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.Dynamic;
import com.mojang.serialization.DynamicOps;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import net.minecraft.advancements.critereon.EntityPredicate;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.component.TypedDataComponent;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;

/**
 * The current game's entity predicate format, read by 1.21.1's {@link EntityPredicate} codec. Natively an entity predicate
 * is a map of namespaced sub-predicates ({@code minecraft:flags}, {@code minecraft:entity_type},
 * {@code minecraft:type_specific/sheep}, {@code minecraft:components}, {@code minecraft:entity_tags}, ...); 1.21.1 ignores
 * those keys, so a native loot table such as the sheep's would match every entity. Native-format input is translated to
 * the 1.21.1 fields; the parts 1.21.1 has no field for (exact {@code components} and {@code entity_tags}) are kept with the
 * decoded predicate and checked in {@code matches} (EntityPredicateMixin).
 */
public final class NativeEntityPredicates {
    private static final Set<String> NATIVE_ONLY = Set.of("entity_type", "components", "predicates", "entity_tags");
    private static final Set<String> NESTED = Set.of("vehicle", "passenger", "targeted_entity");
    private static final Map<EntityPredicate, Extras> EXTRAS = new MapMaker().weakKeys().makeMap();

    private NativeEntityPredicates() {
    }

    /** What a native predicate checks that 1.21.1's record has no field for. */
    public record Extras(@Nullable DataComponentMap components, @Nullable List<String> anyOf, List<String> allOf, List<String> noneOf,
                         Optional<Optional<Boolean>> sheep,
                         Map<net.minecraft.advancements.critereon.ItemSubPredicate.Type<?>, net.minecraft.advancements.critereon.ItemSubPredicate> partial,
                         com.coolfreeze23.vbparity.rdata.NativeEntityPredicateParts parts) {
        boolean test(Entity entity) {
            for (net.minecraft.advancements.critereon.ItemSubPredicate predicate : this.partial.values()) {
                if (!testPartial(entity, predicate)) {
                    return false;
                }
            }
            // DATA-A07 (6): component ids in predicates require the entity to have that component
            if (!com.coolfreeze23.vbparity.rdata.NativePredicateExtras.anyValueMatches(this.partial, type -> hasComponent(entity, type))) {
                return false;
            }
            if (!this.parts.test(entity)) {
                return false;
            }
            if (this.sheep.isPresent()) {
                if (!(entity instanceof net.minecraft.world.entity.animal.Sheep s)) {
                    return false;
                }
                if (this.sheep.get().isPresent() && s.isSheared() != this.sheep.get().get()) {
                    return false;
                }
            }
            if (this.components != null) {
                for (TypedDataComponent<?> expected : this.components) {
                    if (!Objects.equals(valueOf(entity, expected), expected.value())) {
                        return false;
                    }
                }
            }
            Set<String> tags = entity.getTags();
            // DATA-A07 (4): an explicit any_of (also an empty one) needs one of its tags, as native Optional<List>
            if (this.anyOf != null && this.anyOf.stream().noneMatch(tags::contains)) {
                return false;
            }
            if (!tags.containsAll(this.allOf)) {
                return false;
            }
            return this.noneOf.stream().noneMatch(tags::contains);
        }
    }

    /**
     * Native partial component predicates on an entity ({@code DataComponentPredicate.matches(entity)}): an entity offers
     * only custom name, custom data and its variant components, so of the native predicate types only
     * {@code custom_data} (against the entity's {@code data} compound) and {@code villager/variant} can match; every other
     * type (damage, potion_contents, container, ...) tests a component no entity has and fails, as natively.
     */
    static boolean testPartial(Entity entity, net.minecraft.advancements.critereon.ItemSubPredicate predicate) {
        if (predicate instanceof net.minecraft.advancements.critereon.ItemCustomDataPredicate custom) {
            net.minecraft.nbt.CompoundTag tag = net.minecraft.advancements.critereon.NbtPredicate.getEntityTagToCompare(entity);
            return custom.value().matches(tag.getCompound("data"));
        }
        if (predicate instanceof com.coolfreeze23.vbparity.systems.component.VillagerVariantPredicate villager) {
            return villager.matches(entity);
        }
        return false;
    }

    /** Native {@code entity.get(type) != null} (DATA-A07 AnyValue on an entity). */
    @SuppressWarnings({"unchecked", "rawtypes"})
    static boolean hasComponent(Entity entity, net.minecraft.core.component.DataComponentType<?> type) {
        if (type == DataComponents.CUSTOM_DATA) {
            return !net.minecraft.advancements.critereon.NbtPredicate.getEntityTagToCompare(entity).getCompound("data").isEmpty();
        }
        return valueOf(entity, new TypedDataComponent(type, Boolean.TRUE)) != null;
    }

    /** Native {@code Entity.get(type)}: custom name, custom data and the variant components. */
    @Nullable
    private static Object valueOf(Entity entity, TypedDataComponent<?> expected) {
        if (expected.type() == DataComponents.CUSTOM_NAME) {
            return entity.getCustomName();
        }
        if (com.coolfreeze23.vbparity.village.VillageData.VILLAGER_VARIANT_ID.equals(
                net.minecraft.core.registries.BuiltInRegistries.DATA_COMPONENT_TYPE.getKey(expected.type()))) {
            return entity instanceof net.minecraft.world.entity.npc.VillagerDataHolder holder
                ? net.minecraft.core.registries.BuiltInRegistries.VILLAGER_TYPE.wrapAsHolder(holder.getVariant()) : null;
        }
        return VariantComponents.get(entity, expected.type());
    }

    public static boolean testExtras(EntityPredicate predicate, @Nullable Entity entity) {
        Extras extras = EXTRAS.get(predicate);
        if (extras == null || !NativeComponents.on()) {
            return true;
        }
        return entity != null && extras.test(entity);
    }

    private static String strip(String key) {
        return key.startsWith("minecraft:") ? key.substring("minecraft:".length()) : key;
    }

    private static boolean isNative(String key) {
        return key.contains(":") || NATIVE_ONLY.contains(key) || key.startsWith("type_specific/");
    }

    /** Translates a native-format predicate map to the 1.21.1 shape; extras go to {@code extrasOut}. */
    private static <T> Dynamic<T> translate(Dynamic<T> input, Map<String, Dynamic<T>> extrasOut) {
        Optional<Map<Dynamic<T>, Dynamic<T>>> entries = input.getMapValues().result();
        if (entries.isEmpty()) {
            return input;
        }
        Map<Dynamic<T>, Dynamic<T>> out = new LinkedHashMap<>();
        DynamicOps<T> ops = input.getOps();
        for (Map.Entry<Dynamic<T>, Dynamic<T>> e : entries.get().entrySet()) {
            String key = e.getKey().asString().result().orElse(null);
            if (key == null) {
                continue;
            }
            String k = strip(key);
            Dynamic<T> value = e.getValue();
            if (k.equals("entity_type")) {
                out.put(input.createString("type"), value);
            } else if (k.equals("type_specific/sheep")) {
                // 1.21.1 has no sheep sub-predicate: the native one (sheared) is checked with the extras.
                extrasOut.put("sheep", value);
            } else if (k.equals("type_specific/cube_mob") && com.coolfreeze23.vbparity.shared.ParityConfig.on(
                    com.coolfreeze23.vbparity.shared.ParityConfig.NATIVE_CUBE_MOB_PREDICATE)) {
                // DATA-A07 (3): native CubeMobPredicate matches every cube mob (slimes, magma cubes and sulfur cubes)
                extrasOut.put("cube_mob", value);
            } else if (k.equals("flags") && com.coolfreeze23.vbparity.rdata.NativeEntityPredicateParts.hasNativeFlags(value)) {
                // DATA-A07 (1): is_in_water / is_fall_flying have no 1.21.1 field
                extrasOut.put("flags", value);
                out.put(input.createString(k), com.coolfreeze23.vbparity.rdata.NativeEntityPredicateParts.withoutNativeFlags(value));
            } else if (k.startsWith("type_specific/")) {
                String type = k.substring("type_specific/".length());
                if (type.equals("player") && com.coolfreeze23.vbparity.rdata.NativeEntityPredicateParts.hasNativePlayerParts(value)) {
                    // DATA-A07 (2): food and input have no 1.21.1 field
                    extrasOut.put("player", value);
                    value = com.coolfreeze23.vbparity.rdata.NativeEntityPredicateParts.withoutNativePlayerParts(value);
                }
                String id = "minecraft:" + (type.equals("cube_mob") ? "slime" : type);
                Map<Dynamic<T>, Dynamic<T>> sub = new LinkedHashMap<>(value.getMapValues().result().orElse(Map.of()));
                sub.put(input.createString("type"), input.createString(id));
                out.put(input.createString("type_specific"), mapOf(input, sub));
            } else if (k.equals("components") || k.equals("entity_tags") || k.equals("predicates")) {
                extrasOut.put(k, value);
            } else if (NESTED.contains(k)) {
                out.put(input.createString(k), translate(value, new LinkedHashMap<>()));
            } else {
                out.put(input.createString(k), value);
            }
        }
        return mapOf(input, out);
    }

    private static <T> Dynamic<T> mapOf(Dynamic<T> context, Map<Dynamic<T>, Dynamic<T>> entries) {
        Map<T, T> raw = new LinkedHashMap<>();
        entries.forEach((k, v) -> raw.put(k.getValue(), v.getValue()));
        return new Dynamic<>(context.getOps(), context.getOps().createMap(raw));
    }

    public static Codec<EntityPredicate> wrap(Codec<EntityPredicate> base) {
        return new Codec<>() {
            @Override
            public <T> DataResult<Pair<EntityPredicate, T>> decode(DynamicOps<T> ops, T input) {
                Dynamic<T> dynamic = new Dynamic<>(ops, input);
                Optional<Map<Dynamic<T>, Dynamic<T>>> map = dynamic.getMapValues().result();
                boolean isNativeFormat = map.isPresent() && map.get().keySet().stream()
                    .anyMatch(k -> k.asString().result().map(NativeEntityPredicates::isNative).orElse(false));
                if (!isNativeFormat) {
                    return base.decode(ops, input);
                }
                Map<String, Dynamic<T>> extras = new LinkedHashMap<>();
                Dynamic<T> translated = translate(dynamic, extras);
                return base.decode(ops, translated.getValue()).flatMap(pair -> {
                    if (extras.isEmpty()) {
                        return DataResult.success(pair);
                    }
                    DataComponentMap components = null;
                    if (extras.containsKey("components")) {
                        DataResult<DataComponentMap> c = DataComponentMap.CODEC.parse(extras.get("components"));
                        if (c.error().isPresent()) {
                            return DataResult.error(() -> "Invalid entity components: " + c.error().get().message());
                        }
                        components = c.getOrThrow();
                    }
                    List<String> anyOf = null;
                    List<String> allOf = List.of();
                    List<String> noneOf = List.of();
                    if (extras.containsKey("entity_tags")) {
                        Dynamic<T> tags = extras.get("entity_tags");
                        anyOf = tags.get("any_of").result().isPresent() ? tags.get("any_of").asList(d -> d.asString("")).stream().toList() : null;
                        allOf = tags.get("all_of").asList(d -> d.asString("")).stream().toList();
                        noneOf = tags.get("none_of").asList(d -> d.asString("")).stream().toList();
                    }
                    Optional<Optional<Boolean>> sheep = Optional.empty();
                    if (extras.containsKey("sheep")) {
                        sheep = Optional.of(extras.get("sheep").get("sheared").asBoolean().result());
                    }
                    Map<net.minecraft.advancements.critereon.ItemSubPredicate.Type<?>, net.minecraft.advancements.critereon.ItemSubPredicate> partial = Map.of();
                    if (extras.containsKey("predicates")) {
                        var p = com.coolfreeze23.vbparity.rdata.NativePredicateExtras.subPredicates(
                            net.minecraft.advancements.critereon.ItemSubPredicate.CODEC).parse(extras.get("predicates"));
                        if (p.error().isPresent()) {
                            return DataResult.error(() -> "Invalid entity component predicates: " + p.error().get().message());
                        }
                        partial = p.getOrThrow();
                    }
                    DataResult<com.coolfreeze23.vbparity.rdata.NativeEntityPredicateParts> parts =
                        com.coolfreeze23.vbparity.rdata.NativeEntityPredicateParts.decode(extras);
                    if (parts.error().isPresent()) {
                        return DataResult.error(() -> "Invalid entity predicate: " + parts.error().get().message());
                    }
                    EXTRAS.put(pair.getFirst(), new Extras(components, anyOf, allOf, noneOf, sheep, partial, parts.getOrThrow()));
                    return DataResult.success(pair);
                });
            }

            @Override
            public <T> DataResult<T> encode(EntityPredicate input, DynamicOps<T> ops, T prefix) {
                return base.encode(input, ops, prefix);
            }
        };
    }
}
