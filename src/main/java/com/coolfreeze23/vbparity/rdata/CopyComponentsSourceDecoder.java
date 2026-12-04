package com.coolfreeze23.vbparity.rdata;

import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.MapLike;
import java.util.Optional;
import net.minecraft.world.level.storage.loot.functions.CopyComponentsFunction;
import net.minecraft.world.level.storage.loot.parameters.LootContextParam;

/** DATA-L01: decodes native {@code copy_components} sources (entity targets and {@code tool}) into {@link NativeLootFields#SOURCE_PARAM}. */
public final class CopyComponentsSourceDecoder implements NativeLootFields.Decoder<CopyComponentsFunction> {
    @Override
    public <T> DataResult<CopyComponentsFunction> decode(DynamicOps<T> ops, MapLike<T> input, MapCodec<CopyComponentsFunction> inner) {
        Optional<String> source = NativeLootFields.string(ops, input, "source");
        if (source.isEmpty() || "block_entity".equals(source.get())) {
            return inner.decode(ops, input);
        }
        Optional<LootContextParam<?>> param = NativeLootFields.nativeSource(source.get());
        if (param.isEmpty()) {
            return DataResult.error(() -> "Unknown copy_components source " + source.get());
        }
        return inner.decode(ops, NativeLootFields.with(ops, input, "source", ops.createString("block_entity"))).map(function -> {
            NativeLootFields.SOURCE_PARAM.put(function, param.get());
            return function;
        });
    }
}
