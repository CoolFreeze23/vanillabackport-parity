package com.coolfreeze23.vbparity.fdata.format;

import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.MapLike;
import com.mojang.serialization.RecordBuilder;
import com.mojang.datafixers.util.Pair;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

/**
 * FIN-SERVER-16. The current game reads particle colours with {@code ExtraCodecs.RGB_COLOR_CODEC}: an RGB integer
 * ({@code dust{color:16711680}}) or the float vector. This wraps a 1.21.1 particle codec so an integer colour field is
 * turned into the {@code [r, g, b]} vector it reads. Writing is unchanged (the vector), so saves stay readable.
 */
public final class IntColorFields<A> extends MapCodec<A> {
    private final MapCodec<A> base;
    private final Set<String> fields;

    private IntColorFields(MapCodec<A> base, Set<String> fields) {
        this.base = base;
        this.fields = fields;
    }

    public static <A> MapCodec<A> wrap(MapCodec<A> base, String... fields) {
        return base instanceof IntColorFields<A> ? base : new IntColorFields<>(base, Set.of(fields));
    }

    @Override
    public <T> Stream<T> keys(DynamicOps<T> ops) {
        return this.base.keys(ops);
    }

    @Override
    public <T> DataResult<A> decode(DynamicOps<T> ops, MapLike<T> input) {
        boolean any = false;
        for (String field : this.fields) {
            T value = input.get(field);
            if (value != null && ops.getNumberValue(value).result().isPresent() && ops.getStream(value).result().isEmpty()) {
                any = true;
            }
        }
        if (!any) {
            return this.base.decode(ops, input);
        }
        MapLike<T> converted = new MapLike<>() {
            @Override
            public T get(T key) {
                return ops.getStringValue(key).result().map(this::get).orElseGet(() -> input.get(key));
            }

            @Override
            public T get(String key) {
                T value = input.get(key);
                return value != null && IntColorFields.this.fields.contains(key) ? toVector(ops, value) : value;
            }

            @Override
            public Stream<Pair<T, T>> entries() {
                return input.entries().map(e -> {
                    Optional<String> key = ops.getStringValue(e.getFirst()).result();
                    return key.isPresent() && IntColorFields.this.fields.contains(key.get()) ? Pair.of(e.getFirst(), toVector(ops, e.getSecond())) : e;
                });
            }
        };
        return this.base.decode(ops, converted);
    }

    private static <T> T toVector(DynamicOps<T> ops, T value) {
        Optional<Number> number = ops.getNumberValue(value).result();
        if (number.isEmpty() || ops.getStream(value).result().isPresent()) {
            return value;
        }
        int rgb = number.get().intValue();
        return ops.createList(Stream.of(
            ops.createFloat(((rgb >> 16) & 255) / 255.0F),
            ops.createFloat(((rgb >> 8) & 255) / 255.0F),
            ops.createFloat((rgb & 255) / 255.0F)));
    }

    @Override
    public <T> RecordBuilder<T> encode(A input, DynamicOps<T> ops, RecordBuilder<T> prefix) {
        return this.base.encode(input, ops, prefix);
    }

    @Override
    public String toString() {
        return "IntColorFields[" + this.base + " " + this.fields + "]";
    }
}
