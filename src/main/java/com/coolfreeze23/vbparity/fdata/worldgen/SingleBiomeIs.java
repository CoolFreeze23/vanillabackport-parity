package com.coolfreeze23.vbparity.fdata.worldgen;

import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.MapLike;
import com.mojang.serialization.RecordBuilder;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * FIN-WORLDGEN-03. The current game reads the surface rule {@code biome_is} as a biome holder set, so the native
 * noise settings write a single biome as a plain id ({@code "biome_is": "minecraft:desert"}). 1.21.1 only reads a list;
 * this wraps its codec so a single id is read as a one-entry list. A {@code #tag} is not read: 1.21.1 keeps biome keys
 * and tags are not bound yet when worldgen data loads. Writing is unchanged (the list).
 */
public final class SingleBiomeIs<A> extends MapCodec<A> {
    private static final String FIELD = "biome_is";
    private final MapCodec<A> base;

    private SingleBiomeIs(MapCodec<A> base) {
        this.base = base;
    }

    public static <A> MapCodec<A> wrap(MapCodec<A> base) {
        return base instanceof SingleBiomeIs<A> ? base : new SingleBiomeIs<>(base);
    }

    @Override
    public <T> Stream<T> keys(DynamicOps<T> ops) {
        return this.base.keys(ops);
    }

    private static <T> boolean single(DynamicOps<T> ops, T value) {
        return value != null && ops.getStringValue(value).result().isPresent();
    }

    @Override
    public <T> DataResult<A> decode(DynamicOps<T> ops, MapLike<T> input) {
        if (!single(ops, input.get(FIELD))) {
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
                return FIELD.equals(key) && single(ops, value) ? ops.createList(Stream.of(value)) : value;
            }

            @Override
            public Stream<Pair<T, T>> entries() {
                return input.entries().map(e -> {
                    Optional<String> key = ops.getStringValue(e.getFirst()).result();
                    return key.isPresent() && FIELD.equals(key.get()) && single(ops, e.getSecond())
                        ? Pair.of(e.getFirst(), ops.createList(Stream.of(e.getSecond()))) : e;
                });
            }
        };
        return this.base.decode(ops, converted);
    }

    @Override
    public <T> RecordBuilder<T> encode(A input, DynamicOps<T> ops, RecordBuilder<T> prefix) {
        return this.base.encode(input, ops, prefix);
    }

    @Override
    public String toString() {
        return "SingleBiomeIs[" + this.base + "]";
    }
}
