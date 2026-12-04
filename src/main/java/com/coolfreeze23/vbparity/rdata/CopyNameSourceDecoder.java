package com.coolfreeze23.vbparity.rdata;

import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.MapLike;
import java.util.Optional;
import java.util.Set;
import net.minecraft.world.level.storage.loot.functions.CopyNameFunction;
import net.minecraft.world.level.storage.loot.parameters.LootContextParam;

/** DATA-L01: decodes native {@code copy_name} sources into {@link NativeLootFields#SOURCE_PARAM}; 1.21.1 names decode as before. */
public final class CopyNameSourceDecoder implements NativeLootFields.Decoder<CopyNameFunction> {
    @Override
    public <T> DataResult<CopyNameFunction> decode(DynamicOps<T> ops, MapLike<T> input, MapCodec<CopyNameFunction> inner) {
        Optional<String> source = NativeLootFields.string(ops, input, "source");
        if (source.isEmpty() || Set.of("this", "attacking_entity", "last_damage_player", "block_entity").contains(source.get())) {
            return inner.decode(ops, input);
        }
        Optional<LootContextParam<?>> param = NativeLootFields.nativeSource(source.get());
        if (param.isEmpty() || "tool".equals(source.get())) {
            return DataResult.error(() -> "Unknown copy_name source " + source.get());
        }
        return inner.decode(ops, NativeLootFields.with(ops, input, "source", ops.createString("this"))).map(function -> {
            NativeLootFields.SOURCE_PARAM.put(function, param.get());
            return function;
        });
    }
}
