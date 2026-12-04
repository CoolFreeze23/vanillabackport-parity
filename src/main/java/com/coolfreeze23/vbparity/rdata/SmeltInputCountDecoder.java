package com.coolfreeze23.vbparity.rdata;

import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.MapLike;
import net.minecraft.world.level.storage.loot.functions.SmeltItemFunction;

/** DATA-L01: decodes native {@code furnace_smelt} {@code use_input_count} (default true) into {@link NativeLootFields#SMELT_ONE_INPUT}. */
public final class SmeltInputCountDecoder implements NativeLootFields.Decoder<SmeltItemFunction> {
    @Override
    public <T> DataResult<SmeltItemFunction> decode(DynamicOps<T> ops, MapLike<T> input, MapCodec<SmeltItemFunction> inner) {
        T flag = input.get("use_input_count");
        DataResult<SmeltItemFunction> result = inner.decode(ops, input);
        if (flag == null) {
            return result;
        }
        return ops.getBooleanValue(flag).flatMap(use -> result.map(function -> {
            if (!use) {
                NativeLootFields.SMELT_ONE_INPUT.put(function, Boolean.TRUE);
            }
            return function;
        }));
    }
}
