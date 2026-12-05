package com.coolfreeze23.vbparity.fformats.format;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.FastColor;
import org.joml.Vector3f;

/** Codec helpers of the current game that 1.21.1's ExtraCodecs lacks. */
public final class FfCodecs {
    /** Native ExtraCodecs.RGB_COLOR_CODEC: an int, or three floats 0..1 (alpha 1). */
    public static final Codec<Integer> RGB_COLOR = Codec.withAlternative(Codec.INT, ExtraCodecs.VECTOR3F,
        v -> FastColor.ARGB32.colorFromFloat(1.0F, v.x(), v.y(), v.z()));

    private FfCodecs() {
    }

    /** Native ExtraCodecs.compactListCodec: one element or a list. */
    public static <E> Codec<List<E>> compactList(Codec<E> element) {
        return Codec.either(element.listOf(), element)
            .xmap(e -> e.map(l -> l, List::of), v -> v.size() == 1 ? Either.right(v.get(0)) : Either.left(v));
    }

    public static <E> Codec<List<E>> nonEmptyList(Codec<List<E>> codec) {
        return codec.validate(l -> l.isEmpty() ? DataResult.error(() -> "List must have contents") : DataResult.success(l));
    }

    public static <K, V> Codec<Map<K, V>> nonEmptyMap(Codec<Map<K, V>> codec) {
        return codec.validate(m -> m.isEmpty() ? DataResult.error(() -> "Map must have contents") : DataResult.success(m));
    }

    public static Codec<Float> floatRange(float min, float max) {
        return Codec.FLOAT.validate(f -> f >= min && f <= max
            ? DataResult.success(f) : DataResult.error(() -> "Value " + f + " outside of range [" + min + ":" + max + "]"));
    }

    /** Native ExtraCodecs.LateBoundIdMapper keyed by an id (bare names are minecraft:). */
    public static final class IdMapper<V> {
        private final Map<ResourceLocation, V> byId = new HashMap<>();
        private final Map<V, ResourceLocation> byValue = new HashMap<>();
        private final Codec<V> codec = ResourceLocation.CODEC.flatXmap(
            id -> {
                V v = this.byId.get(id);
                return v != null ? DataResult.success(v) : DataResult.error(() -> "Unknown id: " + id);
            },
            v -> {
                ResourceLocation id = this.byValue.get(v);
                return id != null ? DataResult.success(id) : DataResult.error(() -> "Unknown value: " + v);
            });

        public IdMapper<V> put(String name, V value) {
            ResourceLocation id = ResourceLocation.withDefaultNamespace(name);
            this.byId.put(id, value);
            this.byValue.put(value, id);
            return this;
        }

        public Codec<V> codec() {
            return this.codec;
        }

        public boolean contains(ResourceLocation id) {
            return this.byId.containsKey(id);
        }
    }

    /** {@code Vector3f} constant helper. */
    static Vector3f vec(float x, float y, float z) {
        return new Vector3f(x, y, z);
    }

    /** Unit map codec. */
    static <T> MapCodec<T> unit(T value) {
        return MapCodec.unit(value);
    }
}
