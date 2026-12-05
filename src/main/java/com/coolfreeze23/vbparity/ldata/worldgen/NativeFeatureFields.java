package com.coolfreeze23.vbparity.ldata.worldgen;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.Dynamic;
import com.mojang.serialization.DynamicOps;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import net.minecraft.core.HolderSet;
import net.minecraft.core.RegistryCodecs;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.blockpredicates.BlockPredicate;
import org.jetbrains.annotations.Nullable;

/**
 * DATA-F05: native (26.x) feature configuration fields that the 1.21.1 codecs ignore or reject. The 1.21.1 codec of each
 * configuration is wrapped: the native fields are read from the same JSON and kept on the configuration object
 * ({@link Holder}, added by the {@code ldata.mixin.*ConfigMixin}s), and the feature mixins use them where native code
 * reads them. A block list written inline (an id or a list instead of {@code #tag}), which the 1.21.1 tag-only codecs
 * reject, is handed to them as a placeholder tag and kept as a holder set. JSON without native fields decodes exactly as
 * before and nothing is attached, so 1.21.1 data keeps 1.21.1 behaviour.
 * <ul>
 * <li>huge mushrooms: {@code can_place_on} (native {@code AbstractHugeMushroomFeature.isValidPosition});</li>
 * <li>lakes: {@code can_place_feature}, {@code can_replace_with_air_or_fluid}, {@code can_replace_with_barrier};</li>
 * <li>large dripstone: {@code replaceable_blocks} (the column scan's base test);</li>
 * <li>root systems: {@code level_test_distance} / {@code max_level_deviation} (native level test in
 * {@code spaceForTree}) and an inline {@code root_replaceable};</li>
 * <li>vegetation patches: an inline {@code replaceable};</li>
 * <li>geodes: an inline {@code cannot_replace}, and {@code invalid_blocks}, which 1.21.1 ignores for its hard-coded
 * {@code #geode_invalid_blocks}.</li>
 * </ul>
 */
public final class NativeFeatureFields {
    /** Stands in for an inline block list in the 1.21.1 tag field; never filled, never read once the list is kept. */
    public static final String INLINE_PLACEHOLDER = "#vbparity:native_inline_block_list";

    private NativeFeatureFields() {
    }

    /** Implemented by the configurations (mixins). */
    public interface Holder {
        @Nullable
        Object vbp$nativeFields();

        void vbp$setNativeFields(Object fields);
    }

    /** A native {@code HolderSet<Block>} field: a tag or an inline list. */
    public record BlockList(@Nullable TagKey<Block> tag, @Nullable HolderSet<Block> set) {
        public boolean test(BlockState state) {
            return this.tag != null ? state.is(this.tag) : state.is(this.set);
        }
    }

    public record MushroomFields(BlockPredicate canPlaceOn) {
    }

    public record LakeFields(@Nullable BlockPredicate canPlaceFeature, @Nullable BlockPredicate canReplaceWithAirOrFluid,
                             @Nullable BlockPredicate canReplaceWithBarrier) {
    }

    public record DripstoneFields(BlockList replaceableBlocks) {
    }

    public record RootFields(int levelTestDistance, int maxLevelDeviation, @Nullable BlockList rootReplaceable) {
    }

    public record VegetationFields(BlockList replaceable) {
    }

    public record GeodeFields(@Nullable BlockList cannotReplace, @Nullable BlockList invalidBlocks) {
    }

    public static boolean enabled() {
        return ParityConfig.on(ParityConfig.NATIVE_WORLDGEN_CONFIG_FIELDS);
    }

    /** The native fields of a configuration, if it has them of that kind and the switch is on. */
    @Nullable
    public static <F> F of(Object config, Class<F> kind) {
        if (enabled() && config instanceof Holder holder && kind.isInstance(holder.vbp$nativeFields())) {
            return kind.cast(holder.vbp$nativeFields());
        }
        return null;
    }

    public static boolean test(@Nullable BlockPredicate predicate, Object level, net.minecraft.core.BlockPos pos) {
        return predicate == null || !(level instanceof WorldGenLevel worldGenLevel) || predicate.test(worldGenLevel, pos);
    }

    /** Reads the native fields from the configuration JSON: empty when there are none. */
    @FunctionalInterface
    public interface Reader {
        <T> DataResult<Optional<Object>> read(Dynamic<T> json);
    }

    /**
     * The 1.21.1 codec, plus the native fields of {@code reader}. {@code tagFields} are the 1.21.1 tag-only fields that
     * native writes as holder sets; inline values reach the 1.21.1 codec as {@link #INLINE_PLACEHOLDER}.
     */
    public static <C> Codec<C> wrap(Codec<C> original, List<String> tagFields, Reader reader) {
        return new Codec<C>() {
            @Override
            public <T> DataResult<Pair<C, T>> decode(DynamicOps<T> ops, T input) {
                if (!enabled() || ops.getMap(input).error().isPresent()) {
                    return original.decode(ops, input);
                }
                Dynamic<T> json = new Dynamic<>(ops, input);
                Dynamic<T> for121 = json;
                for (String field : tagFields) {
                    Optional<Dynamic<T>> value = json.get(field).result();
                    if (value.isPresent() && !isTagString(value.get())) {
                        for121 = for121.set(field, json.createString(INLINE_PLACEHOLDER));
                    }
                }
                Dynamic<T> decodeInput = for121;
                return reader.read(json).flatMap(fields -> original.decode(ops, decodeInput.getValue()).map(pair -> {
                    if (fields.isPresent() && pair.getFirst() instanceof Holder holder) {
                        holder.vbp$setNativeFields(fields.get());
                    }
                    return pair;
                }));
            }

            @Override
            public <T> DataResult<T> encode(C input, DynamicOps<T> ops, T prefix) {
                return original.encode(input, ops, prefix);
            }

            @Override
            public String toString() {
                return "NativeFields[" + original + "]";
            }
        };
    }

    static boolean isTagString(Dynamic<?> value) {
        return value.asString().result().map(s -> s.startsWith("#")).orElse(false);
    }

    /** An optional native field; absent reads as an empty optional. */
    static <T, R> DataResult<Optional<R>> optional(Dynamic<T> json, String field, Function<Dynamic<T>, DataResult<R>> parser) {
        Optional<Dynamic<T>> value = json.get(field).result();
        if (value.isEmpty()) {
            return DataResult.success(Optional.empty());
        }
        return parser.apply(value.get()).map(Optional::of).mapError(error -> field + ": " + error);
    }

    static <T> DataResult<BlockPredicate> predicate(Dynamic<T> value) {
        return BlockPredicate.CODEC.parse(value);
    }

    /** A native {@code RegistryCodecs.homogeneousList(BLOCK)} value: {@code #tag}, an id or a list of ids. */
    static <T> DataResult<BlockList> blockList(Dynamic<T> value) {
        if (isTagString(value)) {
            return TagKey.hashedCodec(Registries.BLOCK).parse(value).map(tag -> new BlockList(tag, null));
        }
        return RegistryCodecs.homogeneousList(Registries.BLOCK).parse(value).map(set -> new BlockList(null, set));
    }

    /** A native holder-set field kept only when written inline (a {@code #tag} decodes through the 1.21.1 field). */
    static <T> DataResult<Optional<BlockList>> inlineBlockList(Dynamic<T> json, String field) {
        Optional<Dynamic<T>> value = json.get(field).result();
        if (value.isEmpty() || isTagString(value.get())) {
            return DataResult.success(Optional.empty());
        }
        return blockList(value.get()).map(Optional::of).mapError(error -> field + ": " + error);
    }

    // ------------------------------------------------------------------ readers

    public static <C> Codec<C> mushroom(Codec<C> original) {
        return wrap(original, List.of(), new Reader() {
            @Override
            public <T> DataResult<Optional<Object>> read(Dynamic<T> json) {
                return optional(json, "can_place_on", NativeFeatureFields::predicate).map(p -> p.<Object>map(MushroomFields::new));
            }
        });
    }

    public static <C> Codec<C> lake(Codec<C> original) {
        return wrap(original, List.of(), new Reader() {
            @Override
            public <T> DataResult<Optional<Object>> read(Dynamic<T> json) {
                return optional(json, "can_place_feature", NativeFeatureFields::predicate).flatMap(place ->
                    optional(json, "can_replace_with_air_or_fluid", NativeFeatureFields::predicate).flatMap(fill ->
                        optional(json, "can_replace_with_barrier", NativeFeatureFields::predicate).map(barrier ->
                            place.isEmpty() && fill.isEmpty() && barrier.isEmpty() ? Optional.empty()
                                : Optional.<Object>of(new LakeFields(place.orElse(null), fill.orElse(null), barrier.orElse(null))))));
            }
        });
    }

    public static <C> Codec<C> dripstone(Codec<C> original) {
        return wrap(original, List.of(), new Reader() {
            @Override
            public <T> DataResult<Optional<Object>> read(Dynamic<T> json) {
                return optional(json, "replaceable_blocks", NativeFeatureFields::blockList).map(list -> list.<Object>map(DripstoneFields::new));
            }
        });
    }

    public static <C> Codec<C> rootSystem(Codec<C> original) {
        return wrap(original, List.of("root_replaceable"), new Reader() {
            @Override
            public <T> DataResult<Optional<Object>> read(Dynamic<T> json) {
                return optional(json, "level_test_distance", v -> Codec.intRange(0, 16).parse(v)).flatMap(distance ->
                    optional(json, "max_level_deviation", v -> Codec.intRange(0, 64).parse(v)).flatMap(deviation ->
                        inlineBlockList(json, "root_replaceable").map(list ->
                            distance.isEmpty() && deviation.isEmpty() && list.isEmpty() ? Optional.empty()
                                : Optional.<Object>of(new RootFields(distance.orElse(0), deviation.orElse(0), list.orElse(null))))));
            }
        });
    }

    public static <C> Codec<C> vegetationPatch(Codec<C> original) {
        return wrap(original, List.of("replaceable"), new Reader() {
            @Override
            public <T> DataResult<Optional<Object>> read(Dynamic<T> json) {
                return inlineBlockList(json, "replaceable").map(list -> list.<Object>map(VegetationFields::new));
            }
        });
    }

    public static <C> Codec<C> geodeBlocks(Codec<C> original) {
        return wrap(original, List.of("cannot_replace", "invalid_blocks"), new Reader() {
            @Override
            public <T> DataResult<Optional<Object>> read(Dynamic<T> json) {
                return inlineBlockList(json, "cannot_replace").flatMap(cannot ->
                    inlineBlockList(json, "invalid_blocks").map(invalid ->
                        cannot.isEmpty() && invalid.isEmpty() ? Optional.empty()
                            : Optional.<Object>of(new GeodeFields(cannot.orElse(null), invalid.orElse(null)))));
            }
        });
    }
}
