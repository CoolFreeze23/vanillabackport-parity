package com.coolfreeze23.vbparity.systems.command.dialog;

import com.google.common.base.Suppliers;
import com.mojang.datafixers.util.Either;
import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.MapCodec;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.Util;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.StringUtil;

/** Codec helpers of the current game that 1.21.1 lacks, and the type registries the dialog system dispatches on. */
public final class DialogCodecs {
    private DialogCodecs() {
    }

    /** Native {@code ExtraCodecs.CHAT_STRING}. */
    public static final Codec<String> CHAT_STRING = Codec.STRING.validate(string -> {
        for (int i = 0; i < string.length(); i++) {
            char c = string.charAt(i);
            if (!StringUtil.isAllowedChatCharacter(c)) {
                return DataResult.error(() -> "Disallowed chat character: '" + c + "'");
            }
        }
        return DataResult.success(string);
    });

    /** Native {@code ExtraCodecs.UNTRUSTED_URI}. */
    public static final Codec<URI> UNTRUSTED_URI = Codec.STRING.comapFlatMap(string -> {
        try {
            return DataResult.success(Util.parseAndValidateUntrustedUri(string));
        } catch (URISyntaxException e) {
            return DataResult.error(e::getMessage);
        }
    }, URI::toString);

    /** Native {@code ExtraCodecs.compactListCodec}. */
    public static <E> Codec<List<E>> compactList(Codec<E> elementCodec) {
        return Codec.either(elementCodec.listOf(), elementCodec)
            .xmap(e -> e.map(l -> l, List::of), v -> v.size() == 1 ? Either.right(v.getFirst()) : Either.left(v));
    }

    /** A codec resolved on first use, for the codecs that refer to each other (dialogs inside dialog actions). */
    public static <A> Codec<A> lazy(Supplier<Codec<A>> supplier) {
        com.google.common.base.Supplier<Codec<A>> memo = Suppliers.memoize(supplier::get);
        return new Codec<>() {
            @Override
            public <T> DataResult<Pair<A, T>> decode(DynamicOps<T> ops, T input) {
                return memo.get().decode(ops, input);
            }

            @Override
            public <T> DataResult<T> encode(A input, DynamicOps<T> ops, T prefix) {
                return memo.get().encode(input, ops, prefix);
            }

            @Override
            public String toString() {
                return "Lazy[" + memo.get() + "]";
            }
        };
    }

    private static final ThreadLocal<int[]> DEPTH = ThreadLocal.withInitial(() -> new int[1]);

    /** Limits nesting while encoding, so a dialog list that contains itself fails instead of recursing forever. */
    public static <A> Codec<A> depthGuarded(Codec<A> codec, int maxDepth) {
        return new Codec<>() {
            @Override
            public <T> DataResult<Pair<A, T>> decode(DynamicOps<T> ops, T input) {
                return codec.decode(ops, input);
            }

            @Override
            public <T> DataResult<T> encode(A input, DynamicOps<T> ops, T prefix) {
                int[] depth = DEPTH.get();
                if (depth[0] >= maxDepth) {
                    return DataResult.error(() -> "Dialogs nested deeper than " + maxDepth);
                }
                depth[0]++;
                try {
                    return codec.encode(input, ops, prefix);
                } finally {
                    depth[0]--;
                }
            }
        };
    }

    /**
     * A built-in type registry like native {@code BuiltInRegistries.DIALOG_TYPE}: ids under {@code minecraft:}, read by
     * {@code byNameCodec()} (so {@code "notice"} and {@code "minecraft:notice"} both work). Filled on first use.
     */
    public static final class TypeRegistry<T> {
        private final String name;
        private final com.google.common.base.Supplier<Map<ResourceLocation, T>> entries;

        public TypeRegistry(String name, Consumer<Map<ResourceLocation, T>> bootstrap) {
            this.name = name;
            this.entries = Suppliers.<Map<ResourceLocation, T>>memoize(() -> {
                Map<ResourceLocation, T> map = new LinkedHashMap<>();
                bootstrap.accept(map);
                return map;
            });
        }

        public Map<ResourceLocation, T> entries() {
            return entries.get();
        }

        public Codec<T> byNameCodec() {
            return ResourceLocation.CODEC.comapFlatMap(id -> {
                T value = entries.get().get(id);
                return value != null ? DataResult.success(value) : DataResult.error(() -> "Unknown registry key in " + name + ": " + id);
            }, value -> {
                for (Map.Entry<ResourceLocation, T> e : entries.get().entrySet()) {
                    if (e.getValue() == value) {
                        return e.getKey();
                    }
                }
                throw new IllegalStateException("Unregistered " + name + " entry " + value);
            });
        }
    }

    public static <V> void reg(Map<ResourceLocation, MapCodec<? extends V>> map, String path, MapCodec<? extends V> codec) {
        map.put(ResourceLocation.withDefaultNamespace(path), codec);
    }
}
