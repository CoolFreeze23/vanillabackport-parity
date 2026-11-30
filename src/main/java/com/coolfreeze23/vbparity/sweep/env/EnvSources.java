package com.coolfreeze23.vbparity.sweep.env;

import com.google.common.collect.MapMaker;
import com.google.gson.JsonElement;
import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.JsonOps;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.dimension.DimensionType;
import org.jetbrains.annotations.Nullable;

/**
 * The native-only fields of 26.2 dimension type and biome files ({@code attributes}, {@code timelines},
 * {@code default_clock}). 1.21.1's record codecs ignore unknown fields, so the decoders are wrapped: the vanilla value is
 * decoded as before, and the extra fields are kept as raw JSON next to the decoded instance (weak identity keys), to be
 * decoded with full registry access once the registries and tags are loaded. Encoding is unchanged, so what 1.21.1
 * writes or sends is exactly what it wrote before.
 */
public final class EnvSources {
    public static final Set<String> DIMENSION_FIELDS = Set.of("attributes", "timelines", "default_clock");
    public static final Set<String> BIOME_FIELDS = Set.of("attributes");
    private static final Map<Object, Map<String, JsonElement>> EXTRA = new MapMaker().weakKeys().concurrencyLevel(4).makeMap();

    private EnvSources() {
    }

    public static Codec<DimensionType> wrapDimension(Codec<DimensionType> inner) {
        return wrap(inner, DIMENSION_FIELDS);
    }

    public static Codec<Biome> wrapBiome(Codec<Biome> inner) {
        return wrap(inner, BIOME_FIELDS);
    }

    @Nullable
    public static JsonElement extra(Object decoded, String field) {
        Map<String, JsonElement> fields = EXTRA.get(decoded);
        return fields == null ? null : fields.get(field);
    }

    private static <A> Codec<A> wrap(Codec<A> inner, Set<String> fields) {
        return new Codec<>() {
            @Override
            public <T> DataResult<Pair<A, T>> decode(DynamicOps<T> ops, T input) {
                DataResult<Pair<A, T>> result = inner.decode(ops, input);
                result.result().ifPresent(pair -> capture(ops, input, pair.getFirst(), fields));
                return result;
            }

            @Override
            public <T> DataResult<T> encode(A input, DynamicOps<T> ops, T prefix) {
                return inner.encode(input, ops, prefix);
            }

            @Override
            public String toString() {
                return inner + "[native fields]";
            }
        };
    }

    private static <T> void capture(DynamicOps<T> ops, T input, Object decoded, Set<String> fields) {
        ops.getMap(input).result().ifPresent(map -> {
            Map<String, JsonElement> found = null;
            for (String field : fields) {
                T value = map.get(field);
                if (value != null) {
                    if (found == null) {
                        found = new HashMap<>();
                    }
                    found.put(field, ops.convertTo(JsonOps.INSTANCE, value));
                }
            }
            if (found != null) {
                EXTRA.put(decoded, Map.copyOf(found));
            }
        });
    }
}
