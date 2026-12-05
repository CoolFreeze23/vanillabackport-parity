package com.coolfreeze23.vbparity.rem.worldgen;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.MapLike;
import com.mojang.serialization.RecordBuilder;
import java.util.stream.Stream;
import net.minecraft.core.registries.Registries;

/**
 * FIN-WORLDGEN-03 (removal). Native 26.2 no longer registers the {@code weird_scaled_sampler} density function type,
 * so a datapack file that uses it fails to load. 1.21.1's own worldgen data (the vanilla pack) uses it for caves, and
 * mods built for 1.21.1 may too, so the type stays registered; it only fails while a registry element is read from a
 * pack that is not a known pack (a world or server datapack: the vanilla pack and every mod pack are known packs).
 * Switch {@code native_density_function_types}.
 */
public final class PackDensityFunctions {
    private PackDensityFunctions() {
    }

    private static final ThreadLocal<Boolean> FROM_DATAPACK = ThreadLocal.withInitial(() -> Boolean.FALSE);

    public static final String TYPE = "minecraft:weird_scaled_sampler";

    /** Native's error for an unregistered dispatch type. */
    public static String error() {
        return "Unknown registry key in " + Registries.DENSITY_FUNCTION_TYPE + ": " + TYPE;
    }

    public static boolean readingDatapack() {
        return FROM_DATAPACK.get();
    }

    /** Runs a registry element read with the datapack flag set as given; returns the previous flag. */
    public static boolean enter(boolean datapack) {
        boolean previous = FROM_DATAPACK.get();
        FROM_DATAPACK.set(datapack);
        return previous;
    }

    public static void exit(boolean previous) {
        FROM_DATAPACK.set(previous);
    }

    public static boolean rejects() {
        return readingDatapack() && ParityConfig.on(ParityConfig.NATIVE_DENSITY_FUNCTION_TYPES);
    }

    /** The weird_scaled_sampler data codec, failing to decode inside a datapack file. Encoding is unchanged. */
    public static <A> MapCodec<A> rejectingInDatapacks(MapCodec<A> codec) {
        return new MapCodec<>() {
            @Override
            public <T> Stream<T> keys(DynamicOps<T> ops) {
                return codec.keys(ops);
            }

            @Override
            public <T> DataResult<A> decode(DynamicOps<T> ops, MapLike<T> input) {
                if (rejects()) {
                    return DataResult.error(PackDensityFunctions::error);
                }
                return codec.decode(ops, input);
            }

            @Override
            public <T> RecordBuilder<T> encode(A input, DynamicOps<T> ops, RecordBuilder<T> prefix) {
                return codec.encode(input, ops, prefix);
            }

            @Override
            public String toString() {
                return codec.toString();
            }
        };
    }
}
