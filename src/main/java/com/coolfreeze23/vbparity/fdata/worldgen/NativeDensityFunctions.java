package com.coolfreeze23.vbparity.fdata.worldgen;

import com.google.common.collect.Comparators;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.doubles.DoubleArrayList;
import it.unimi.dsi.fastutil.doubles.DoubleList;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.util.Mth;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.neoforged.neoforge.registries.RegisterEvent;

/**
 * FIN-WORLDGEN-03. Density function types of the current game that 1.21.1 lacks: {@code interval_select},
 * {@code find_top_surface} and {@code invert} (ports of the native DensityFunctions records).
 */
public final class NativeDensityFunctions {
    private NativeDensityFunctions() {
    }

    private static final Codec<Double> NOISE_VALUE = Codec.doubleRange(-1000000.0, 1000000.0);

    /** Registers the three types under minecraft: when nothing else did. */
    public static void register(RegisterEvent event) {
        event.register(Registries.DENSITY_FUNCTION_TYPE, helper -> {
            register(helper, "interval_select", IntervalSelect.CODEC);
            register(helper, "find_top_surface", FindTopSurface.CODEC);
            register(helper, "invert", Invert.CODEC);
        });
    }

    private static void register(RegisterEvent.RegisterHelper<MapCodec<? extends DensityFunction>> helper, String name,
                                 KeyDispatchDataCodec<? extends DensityFunction> codec) {
        ResourceLocation id = ResourceLocation.withDefaultNamespace(name);
        if (!BuiltInRegistries.DENSITY_FUNCTION_TYPE.containsKey(id)) {
            helper.register(id, codec.codec());
        }
    }

    /** Native IntervalSelect: the first function whose threshold is above the input, else the last one. */
    public record IntervalSelect(DensityFunction input, DoubleList thresholds, List<DensityFunction> functions) implements DensityFunction {
        private static final Codec<DoubleList> THRESHOLDS = NOISE_VALUE.listOf().xmap(DoubleArrayList::new, Function.identity());
        public static final MapCodec<IntervalSelect> DATA_CODEC = RecordCodecBuilder.<IntervalSelect>mapCodec(i -> i.group(
            DensityFunction.HOLDER_HELPER_CODEC.fieldOf("input").forGetter(IntervalSelect::input),
            THRESHOLDS.fieldOf("thresholds").forGetter(IntervalSelect::thresholds),
            DensityFunction.HOLDER_HELPER_CODEC.listOf().validate(l -> l.size() >= 2 ? DataResult.success(l)
                : DataResult.error(() -> "List must have at least 2 elements")).fieldOf("functions").forGetter(IntervalSelect::functions)
        ).apply(i, IntervalSelect::new)).validate(IntervalSelect::validate);
        public static final KeyDispatchDataCodec<IntervalSelect> CODEC = KeyDispatchDataCodec.of(DATA_CODEC);

        private DataResult<IntervalSelect> validate() {
            if (this.thresholds.size() != this.functions.size() - 1) {
                return DataResult.error(() -> "Expected " + (this.functions.size() - 1) + " thresholds for " + this.functions.size()
                    + " functions, but got " + this.thresholds.size());
            }
            return !Comparators.isInOrder(this.thresholds, Double::compare)
                ? DataResult.error(() -> "Threshold values must be ordered from smallest to largest") : DataResult.success(this);
        }

        private double select(FunctionContext context, double value) {
            for (int i = 0; i < this.thresholds.size(); i++) {
                if (value < this.thresholds.getDouble(i)) {
                    return this.functions.get(i).compute(context);
                }
            }
            return this.functions.get(this.functions.size() - 1).compute(context);
        }

        @Override
        public double compute(FunctionContext context) {
            return this.select(context, this.input.compute(context));
        }

        @Override
        public void fillArray(double[] array, ContextProvider contextProvider) {
            this.input.fillArray(array, contextProvider);
            for (int i = 0; i < array.length; i++) {
                array[i] = this.select(contextProvider.forIndex(i), array[i]);
            }
        }

        @Override
        public DensityFunction mapAll(Visitor visitor) {
            List<DensityFunction> mapped = new ArrayList<>(this.functions.size());
            for (DensityFunction function : this.functions) {
                mapped.add(function.mapAll(visitor));
            }
            return visitor.apply(new IntervalSelect(this.input.mapAll(visitor), this.thresholds, List.copyOf(mapped)));
        }

        @Override
        public double minValue() {
            double min = Double.MAX_VALUE;
            for (DensityFunction function : this.functions) {
                min = Math.min(function.minValue(), min);
            }
            return min;
        }

        @Override
        public double maxValue() {
            double max = -Double.MAX_VALUE;
            for (DensityFunction function : this.functions) {
                max = Math.max(function.maxValue(), max);
            }
            return max;
        }

        @Override
        public KeyDispatchDataCodec<? extends DensityFunction> codec() {
            return CODEC;
        }
    }

    /** Native FindTopSurface: scanning down in cell steps from the upper bound, the first height with positive density. */
    public record FindTopSurface(DensityFunction density, DensityFunction upperBound, int lowerBound, int cellHeight) implements DensityFunction {
        public static final MapCodec<FindTopSurface> DATA_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            DensityFunction.HOLDER_HELPER_CODEC.fieldOf("density").forGetter(FindTopSurface::density),
            DensityFunction.HOLDER_HELPER_CODEC.fieldOf("upper_bound").forGetter(FindTopSurface::upperBound),
            Codec.intRange(DimensionType.MIN_Y * 2, DimensionType.MAX_Y * 2).fieldOf("lower_bound").forGetter(FindTopSurface::lowerBound),
            ExtraCodecs.POSITIVE_INT.fieldOf("cell_height").forGetter(FindTopSurface::cellHeight)
        ).apply(i, FindTopSurface::new));
        public static final KeyDispatchDataCodec<FindTopSurface> CODEC = KeyDispatchDataCodec.of(DATA_CODEC);

        @Override
        public double compute(FunctionContext context) {
            int top = Mth.floor(this.upperBound.compute(context) / this.cellHeight) * this.cellHeight;
            if (top <= this.lowerBound) {
                return this.lowerBound;
            }
            for (int y = top; y >= this.lowerBound; y -= this.cellHeight) {
                if (this.density.compute(new SinglePointContext(context.blockX(), y, context.blockZ())) > 0.0) {
                    return y;
                }
            }
            return this.lowerBound;
        }

        @Override
        public void fillArray(double[] array, ContextProvider contextProvider) {
            contextProvider.fillAllDirectly(array, this);
        }

        @Override
        public DensityFunction mapAll(Visitor visitor) {
            return visitor.apply(new FindTopSurface(this.density.mapAll(visitor), this.upperBound.mapAll(visitor), this.lowerBound, this.cellHeight));
        }

        @Override
        public double minValue() {
            return this.lowerBound;
        }

        @Override
        public double maxValue() {
            return Math.max(this.lowerBound, this.upperBound.maxValue());
        }

        @Override
        public KeyDispatchDataCodec<? extends DensityFunction> codec() {
            return CODEC;
        }
    }

    /** Native Mapped.Type.INVERT: 1 / input, unbounded when the input range crosses 0. */
    public record Invert(DensityFunction input, double minValue, double maxValue) implements DensityFunction {
        public static final KeyDispatchDataCodec<Invert> CODEC = KeyDispatchDataCodec.of(
            DensityFunction.HOLDER_HELPER_CODEC.fieldOf("argument").xmap(Invert::create, Invert::input));

        public static Invert create(DensityFunction input) {
            double min = input.minValue();
            double max = input.maxValue();
            return min < 0.0 && max > 0.0 ? new Invert(input, Double.NEGATIVE_INFINITY, Double.POSITIVE_INFINITY) : new Invert(input, 1.0 / max, 1.0 / min);
        }

        @Override
        public double compute(FunctionContext context) {
            return 1.0 / this.input.compute(context);
        }

        @Override
        public void fillArray(double[] array, ContextProvider contextProvider) {
            this.input.fillArray(array, contextProvider);
            for (int i = 0; i < array.length; i++) {
                array[i] = 1.0 / array[i];
            }
        }

        @Override
        public DensityFunction mapAll(Visitor visitor) {
            return visitor.apply(create(this.input.mapAll(visitor)));
        }

        @Override
        public KeyDispatchDataCodec<? extends DensityFunction> codec() {
            return CODEC;
        }
    }
}
