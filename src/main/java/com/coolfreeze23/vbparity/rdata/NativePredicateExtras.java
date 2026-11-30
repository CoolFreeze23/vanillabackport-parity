package com.coolfreeze23.vbparity.rdata;

import com.google.common.collect.MapMaker;
import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.Dynamic;
import com.mojang.serialization.DynamicOps;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.advancements.critereon.ItemSubPredicate;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponentPredicate;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;

/**
 * DATA-A07 (5, 6): native predicate parts 1.21.1 cannot decode. (6) a {@code predicates} key that is a data component
 * id (native {@code AnyValue}: the component is present); (5) block predicate {@code components} and
 * {@code predicates}, tested against the block entity's components, as native {@code matchesComponents}.
 */
public final class NativePredicateExtras {
    /** Component types a decoded {@code predicates} map requires to be present (keyed by the decoded map instance). */
    private static final Map<Object, List<DataComponentType<?>>> ANY_VALUE = new MapMaker().weakKeys().makeMap();

    /** Native block predicate component matchers (exact components + partial predicates), keyed by the predicate. */
    public record BlockComponents(DataComponentPredicate exact, Map<ItemSubPredicate.Type<?>, ItemSubPredicate> partial) {
        public boolean test(@Nullable DataComponentMap components) {
            if (components == null) {
                return false;
            }
            if (!this.exact.test(components)) {
                return false;
            }
            if (this.partial.isEmpty() && !ANY_VALUE.containsKey(this.partial)) {
                return true;
            }
            // the 1.21.1 sub-predicates test an item stack: a carrier without components of its own holds the block entity's
            ItemStack carrier = new ItemStack(Items.STRUCTURE_VOID);
            carrier.applyComponents(components);
            for (ItemSubPredicate predicate : this.partial.values()) {
                if (!predicate.matches(carrier)) {
                    return false;
                }
            }
            return anyValueMatches(this.partial, components::has);
        }
    }

    public static final Map<Object, BlockComponents> BLOCK = new MapMaker().weakKeys().makeMap();

    private NativePredicateExtras() {
    }

    public static boolean anyValueMatches(Map<?, ?> subPredicates, java.util.function.Predicate<DataComponentType<?>> has) {
        List<DataComponentType<?>> required = ANY_VALUE.get(subPredicates);
        if (required == null) {
            return true;
        }
        for (DataComponentType<?> type : required) {
            if (!has.test(type)) {
                return false;
            }
        }
        return true;
    }

    /** The data component types a decoded map requires to be present, or an empty list. */
    public static List<DataComponentType<?>> anyValue(Map<?, ?> subPredicates) {
        return ANY_VALUE.getOrDefault(subPredicates, List.of());
    }

    /** {@code ItemSubPredicate.CODEC} that also accepts native component-id keys (any value). */
    public static Codec<Map<ItemSubPredicate.Type<?>, ItemSubPredicate>> subPredicates(Codec<Map<ItemSubPredicate.Type<?>, ItemSubPredicate>> base) {
        return new Codec<>() {
            @Override
            public <T> DataResult<Pair<Map<ItemSubPredicate.Type<?>, ItemSubPredicate>, T>> decode(DynamicOps<T> ops, T input) {
                Optional<Map<Dynamic<T>, Dynamic<T>>> entries = new Dynamic<>(ops, input).getMapValues().result();
                if (entries.isEmpty()) {
                    return base.decode(ops, input);
                }
                List<DataComponentType<?>> anyValue = new ArrayList<>();
                Map<T, T> kept = new LinkedHashMap<>();
                for (Map.Entry<Dynamic<T>, Dynamic<T>> e : entries.get().entrySet()) {
                    String key = e.getKey().asString().result().orElse(null);
                    ResourceLocation id = key == null ? null : ResourceLocation.tryParse(key);
                    if (id != null && !BuiltInRegistries.ITEM_SUB_PREDICATE_TYPE.containsKey(id) && BuiltInRegistries.DATA_COMPONENT_TYPE.containsKey(id)) {
                        anyValue.add(BuiltInRegistries.DATA_COMPONENT_TYPE.get(id));
                    } else {
                        kept.put(e.getKey().getValue(), e.getValue().getValue());
                    }
                }
                if (anyValue.isEmpty()) {
                    return base.decode(ops, input);
                }
                return base.decode(ops, ops.createMap(kept)).map(pair -> {
                    // a fresh map instance, so the requirement is attached to this predicate only
                    Map<ItemSubPredicate.Type<?>, ItemSubPredicate> own = new LinkedHashMap<>(pair.getFirst());
                    ANY_VALUE.put(own, List.copyOf(anyValue));
                    return Pair.of(own, pair.getSecond());
                });
            }

            @Override
            public <T> DataResult<T> encode(Map<ItemSubPredicate.Type<?>, ItemSubPredicate> input, DynamicOps<T> ops, T prefix) {
                return base.encode(input, ops, prefix);
            }
        };
    }
}
