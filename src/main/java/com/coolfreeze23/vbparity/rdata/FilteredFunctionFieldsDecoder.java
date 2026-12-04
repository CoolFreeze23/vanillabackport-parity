package com.coolfreeze23.vbparity.rdata;

import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.MapLike;
import java.util.Map;
import net.minecraft.world.level.storage.loot.functions.FilteredFunction;
import net.minecraft.world.level.storage.loot.functions.LootItemFunctions;

/**
 * DATA-L01: decodes native {@code filtered} {@code on_pass}/{@code on_fail} ({@code modifier = on_pass}, an empty
 * {@code sequence} when absent; {@code on_fail} kept in {@link NativeLootFields#FILTER_ON_FAIL}).
 */
public final class FilteredFunctionFieldsDecoder implements NativeLootFields.Decoder<FilteredFunction> {
    @Override
    public <T> DataResult<FilteredFunction> decode(DynamicOps<T> ops, MapLike<T> input, MapCodec<FilteredFunction> inner) {
        T pass = input.get("on_pass");
        T fail = input.get("on_fail");
        if (input.get("modifier") != null || pass == null && fail == null) {
            return inner.decode(ops, input);
        }
        T modifier = pass != null ? pass : ops.createMap(Map.of(
            ops.createString("function"), ops.createString("minecraft:sequence"),
            ops.createString("functions"), ops.emptyList()));
        MapLike<T> rewritten = NativeLootFields.with(ops, input, "modifier", modifier);
        DataResult<FilteredFunction> result = inner.decode(ops, rewritten);
        if (fail == null) {
            return result;
        }
        return result.flatMap(function -> LootItemFunctions.ROOT_CODEC.parse(ops, fail).map(onFail -> {
            NativeLootFields.FILTER_ON_FAIL.put(function, onFail);
            return function;
        }));
    }
}
