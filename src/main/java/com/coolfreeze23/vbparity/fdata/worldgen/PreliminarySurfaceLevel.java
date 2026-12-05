package com.coolfreeze23.vbparity.fdata.worldgen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.datafixers.util.Pair;
import java.util.stream.Stream;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.NoiseRouter;

/**
 * FIN-WORLDGEN-03. A noise router in the current game's format has {@code preliminary_surface_level} (the surface
 * height itself) instead of 1.21.1's {@code initial_density_without_jaggedness} (a density whose zero crossing is
 * searched). This stands in the 1.21.1 field and carries the native function; NoiseChunk reads the height from it
 * directly ({@code NoiseChunkPreliminarySurfaceMixin}). As a density it is positive below that height.
 */
public record PreliminarySurfaceLevel(DensityFunction level) implements DensityFunction {
    public static final KeyDispatchDataCodec<PreliminarySurfaceLevel> CODEC = KeyDispatchDataCodec.of(
        DensityFunction.HOLDER_HELPER_CODEC.fieldOf("argument").xmap(PreliminarySurfaceLevel::new, PreliminarySurfaceLevel::level));

    static final String NATIVE_FIELD = "preliminary_surface_level";
    static final String LEGACY_FIELD = "initial_density_without_jaggedness";

    /** The native height at a column: floor of the function at y = 0. */
    public int surfaceAt(int blockX, int blockZ) {
        return Mth.floor(this.level.compute(new SinglePointContext(blockX, 0, blockZ)));
    }

    @Override
    public double compute(FunctionContext context) {
        return context.blockY() <= this.surfaceAt(context.blockX(), context.blockZ()) ? 1.0 : -1.0;
    }

    @Override
    public void fillArray(double[] array, ContextProvider contextProvider) {
        contextProvider.fillAllDirectly(array, this);
    }

    @Override
    public DensityFunction mapAll(Visitor visitor) {
        return visitor.apply(new PreliminarySurfaceLevel(this.level.mapAll(visitor)));
    }

    @Override
    public double minValue() {
        return -1.0;
    }

    @Override
    public double maxValue() {
        return 1.0;
    }

    @Override
    public KeyDispatchDataCodec<? extends DensityFunction> codec() {
        return CODEC;
    }

    /** The 1.21.1 router codec that also reads and writes the native field. */
    public static Codec<NoiseRouter> routerCodec(Codec<NoiseRouter> legacy) {
        return legacy instanceof RouterCodec ? legacy : new RouterCodec(legacy);
    }

    private static <T> T rename(DynamicOps<T> ops, T map, String from, String to) {
        return ops.getMapEntries(map).result().map(consumer -> {
            Stream.Builder<Pair<T, T>> entries = Stream.builder();
            consumer.accept((key, value) -> {
                String name = ops.getStringValue(key).result().orElse(null);
                entries.add(Pair.of(from.equals(name) ? ops.createString(to) : key, value));
            });
            return ops.createMap(entries.build());
        }).orElse(map);
    }

    private record RouterCodec(Codec<NoiseRouter> legacy) implements Codec<NoiseRouter> {
        @Override
        public <T> DataResult<Pair<NoiseRouter, T>> decode(DynamicOps<T> ops, T input) {
            boolean nativeForm = ops.getMap(input).result().map(m -> m.get(NATIVE_FIELD) != null && m.get(LEGACY_FIELD) == null).orElse(false);
            if (!nativeForm) {
                return this.legacy.decode(ops, input);
            }
            return this.legacy.decode(ops, rename(ops, input, NATIVE_FIELD, LEGACY_FIELD)).map(p -> p.mapFirst(r -> new NoiseRouter(
                r.barrierNoise(), r.fluidLevelFloodednessNoise(), r.fluidLevelSpreadNoise(), r.lavaNoise(), r.temperature(), r.vegetation(),
                r.continents(), r.erosion(), r.depth(), r.ridges(), new PreliminarySurfaceLevel(r.initialDensityWithoutJaggedness()),
                r.finalDensity(), r.veinToggle(), r.veinRidged(), r.veinGap())));
        }

        @Override
        public <T> DataResult<T> encode(NoiseRouter input, DynamicOps<T> ops, T prefix) {
            if (!(input.initialDensityWithoutJaggedness() instanceof PreliminarySurfaceLevel p)) {
                return this.legacy.encode(input, ops, prefix);
            }
            NoiseRouter plain = new NoiseRouter(input.barrierNoise(), input.fluidLevelFloodednessNoise(), input.fluidLevelSpreadNoise(), input.lavaNoise(),
                input.temperature(), input.vegetation(), input.continents(), input.erosion(), input.depth(), input.ridges(), p.level(),
                input.finalDensity(), input.veinToggle(), input.veinRidged(), input.veinGap());
            return this.legacy.encodeStart(ops, plain).flatMap(map -> ops.mergeToMap(prefix, ops.getMap(rename(ops, map, LEGACY_FIELD, NATIVE_FIELD))
                .getOrThrow()));
        }
    }
}
