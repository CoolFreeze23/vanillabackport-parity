package com.coolfreeze23.vbparity.sweep.env;

import com.google.common.collect.MapMaker;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.MapLike;
import com.mojang.serialization.RecordBuilder;
import java.util.Map;
import java.util.stream.Stream;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.storage.loot.predicates.TimeCheck;

/**
 * {@code minecraft:time_check} codec with the native {@code clock} field: the decoded clock is kept in {@link #CLOCKS}
 * next to the condition and written back on encode.
 */
public final class TimeCheckClockCodec extends MapCodec<TimeCheck> {
    /** Clock of each decoded condition that named one (weak keys). */
    public static final Map<TimeCheck, ResourceLocation> CLOCKS = new MapMaker().weakKeys().makeMap();

    private final MapCodec<TimeCheck> inner;

    public TimeCheckClockCodec(MapCodec<TimeCheck> inner) {
        this.inner = inner;
    }

    @Override
    public <T> Stream<T> keys(DynamicOps<T> ops) {
        return Stream.concat(this.inner.keys(ops), Stream.of(ops.createString("clock")));
    }

    @Override
    public <T> DataResult<TimeCheck> decode(DynamicOps<T> ops, MapLike<T> input) {
        DataResult<TimeCheck> result = this.inner.decode(ops, input);
        T clock = input.get("clock");
        if (clock == null) {
            return result;
        }
        return result.flatMap(check -> ResourceLocation.CODEC.parse(ops, clock).map(id -> {
            CLOCKS.put(check, id);
            return check;
        }));
    }

    @Override
    public <T> RecordBuilder<T> encode(TimeCheck input, DynamicOps<T> ops, RecordBuilder<T> prefix) {
        RecordBuilder<T> builder = this.inner.encode(input, ops, prefix);
        ResourceLocation clock = CLOCKS.get(input);
        return clock == null ? builder : builder.add("clock", ops.createString(clock.toString()));
    }

    @Override
    public String toString() {
        return this.inner + "[clock]";
    }
}
