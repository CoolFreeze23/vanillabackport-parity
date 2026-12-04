package com.coolfreeze23.vbparity.rdata;

import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.MapLike;
import java.util.Optional;
import net.minecraft.core.RegistryCodecs;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.storage.loot.functions.SetInstrumentFunction;

/**
 * DATA-L01: decodes a native {@code set_instrument} {@code options} holder set. A tag string decodes as 1.21.1; an id
 * or list is kept in {@link NativeLootFields#INSTRUMENT_OPTIONS}.
 */
public final class InstrumentOptionsDecoder implements NativeLootFields.Decoder<SetInstrumentFunction> {
    @Override
    public <T> DataResult<SetInstrumentFunction> decode(DynamicOps<T> ops, MapLike<T> input, MapCodec<SetInstrumentFunction> inner) {
        T options = input.get("options");
        Optional<String> asString = options == null ? Optional.empty() : ops.getStringValue(options).result();
        if (options == null || asString.isPresent() && asString.get().startsWith("#")) {
            return inner.decode(ops, input);
        }
        return RegistryCodecs.homogeneousList(Registries.INSTRUMENT).parse(ops, options).flatMap(set -> inner
            .decode(ops, NativeLootFields.with(ops, input, "options", ops.createString("#minecraft:goat_horns")))
            .map(function -> {
                NativeLootFields.INSTRUMENT_OPTIONS.put(function, set);
                return function;
            }));
    }
}
