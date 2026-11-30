package com.coolfreeze23.vbparity.rdata;

import com.google.common.collect.MapMaker;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.MapLike;
import com.mojang.serialization.RecordBuilder;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;
import net.minecraft.core.HolderSet;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Instrument;
import net.minecraft.world.level.storage.loot.functions.LootItemFunction;
import net.minecraft.world.level.storage.loot.functions.SmeltItemFunction;
import net.minecraft.world.level.storage.loot.parameters.LootContextParam;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

/**
 * DATA-L01: native loot-function fields that the 1.21.1 records have no slot for. The wrapped codecs decode them next
 * to the function (weak maps, as {@code TimeCheckClockMixin} does for {@code clock}) and the function mixins read them.
 */
public final class NativeLootFields {
    /** Native-only context parameters (never filled by 1.21.1 code, so a table reading them finds nothing). */
    public static final LootContextParam<Entity> TARGET_ENTITY = new LootContextParam<>(ResourceLocation.withDefaultNamespace("target_entity"));
    public static final LootContextParam<Entity> INTERACTING_ENTITY = new LootContextParam<>(ResourceLocation.withDefaultNamespace("interacting_entity"));

    /** furnace_smelt functions decoded with {@code use_input_count: false}. */
    public static final Map<Object, Boolean> SMELT_ONE_INPUT = new MapMaker().weakKeys().makeMap();
    /** filtered: the native {@code on_fail} branch, and whether {@code on_pass} was absent (identity). */
    public static final Map<Object, LootItemFunction> FILTER_ON_FAIL = new MapMaker().weakKeys().makeMap();
    /** set_instrument decoded from a native holder set (single id, list or tag). */
    public static final Map<Object, HolderSet<Instrument>> INSTRUMENT_OPTIONS = new MapMaker().weakKeys().makeMap();
    /** copy_name / copy_components decoded with a native source name 1.21.1 lacks: the parameter it reads. */
    public static final Map<Object, LootContextParam<?>> SOURCE_PARAM = new MapMaker().weakKeys().makeMap();

    private NativeLootFields() {
    }

    public static boolean useInputCount(SmeltItemFunction function) {
        return !SMELT_ONE_INPUT.containsKey(function);
    }

    /**
     * Native {@code LootContextArg} entity/block names → 1.21.1 parameter. Names 1.21.1 already knows by another name are
     * aliased; the native-only parameters map to {@link #TARGET_ENTITY} / {@link #INTERACTING_ENTITY}.
     */
    public static Optional<LootContextParam<?>> nativeSource(String name) {
        return Optional.ofNullable(switch (name) {
            case "this" -> LootContextParams.THIS_ENTITY;
            case "attacker", "attacking_entity" -> LootContextParams.ATTACKING_ENTITY;
            case "direct_attacker" -> LootContextParams.DIRECT_ATTACKING_ENTITY;
            case "attacking_player", "last_damage_player" -> LootContextParams.LAST_DAMAGE_PLAYER;
            case "target_entity" -> TARGET_ENTITY;
            case "interacting_entity" -> INTERACTING_ENTITY;
            case "block_entity" -> LootContextParams.BLOCK_ENTITY;
            case "tool" -> LootContextParams.TOOL;
            default -> null;
        });
    }

    /** A copy of {@code input} with {@code key} replaced (or removed when {@code value} is null). */
    public static <T> MapLike<T> with(DynamicOps<T> ops, MapLike<T> input, String key, T value) {
        Map<T, T> map = new LinkedHashMap<>();
        input.entries().forEach(e -> map.put(e.getFirst(), e.getSecond()));
        T k = ops.createString(key);
        map.keySet().removeIf(existing -> ops.getStringValue(existing).result().map(key::equals).orElse(false));
        if (value != null) {
            map.put(k, value);
        }
        return MapLike.forMap(map, ops);
    }

    public static <T> Optional<String> string(DynamicOps<T> ops, MapLike<T> input, String key) {
        T value = input.get(key);
        return value == null ? Optional.empty() : ops.getStringValue(value).result();
    }

    /** Decode hook for {@link #wrap}. */
    public interface Decoder<A> {
        <T> DataResult<A> decode(DynamicOps<T> ops, MapLike<T> input, MapCodec<A> inner);
    }

    /** {@code inner} with a custom decode that may read extra native keys; encoding stays the 1.21.1 one. */
    public static <A> MapCodec<A> wrap(MapCodec<A> inner, String name, Decoder<A> decoder, String... extraKeys) {
        return new MapCodec<>() {
            @Override
            public <T> Stream<T> keys(DynamicOps<T> ops) {
                return Stream.concat(inner.keys(ops), Stream.of(extraKeys).map(ops::createString));
            }

            @Override
            public <T> DataResult<A> decode(DynamicOps<T> ops, MapLike<T> input) {
                return decoder.decode(ops, input, inner);
            }

            @Override
            public <T> RecordBuilder<T> encode(A input, DynamicOps<T> ops, RecordBuilder<T> prefix) {
                return inner.encode(input, ops, prefix);
            }

            @Override
            public String toString() {
                return inner + "[" + name + "]";
            }
        };
    }
}
