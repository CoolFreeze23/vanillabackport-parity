package com.coolfreeze23.vbparity.rdata;

import com.google.common.collect.MapMaker;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.MapLike;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.HolderSet;
import net.minecraft.core.RegistryCodecs;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.structure.templatesystem.ProtectedBlockProcessor;

/**
 * DATA-S04 (2): decodes a native {@code protected_blocks} {@code value} holder set. A tag string decodes as 1.21.1; an
 * id or list is kept in {@link #SETS} next to the processor.
 */
public final class ProtectedBlocksHolderSetDecoder implements NativeLootFields.Decoder<ProtectedBlockProcessor> {
    /** Native holder sets of decoded processors (weak keys). */
    public static final Map<Object, HolderSet<Block>> SETS = new MapMaker().weakKeys().makeMap();

    @Override
    public <T> DataResult<ProtectedBlockProcessor> decode(DynamicOps<T> ops, MapLike<T> input, MapCodec<ProtectedBlockProcessor> inner) {
        T value = input.get("value");
        Optional<String> asString = value == null ? Optional.empty() : ops.getStringValue(value).result();
        if (value == null || asString.isPresent() && asString.get().startsWith("#")) {
            return inner.decode(ops, input);
        }
        return RegistryCodecs.homogeneousList(Registries.BLOCK).parse(ops, value).flatMap(set -> inner
            .decode(ops, NativeLootFields.with(ops, input, "value", ops.createString("#minecraft:features_cannot_replace")))
            .map(processor -> {
                SETS.put(processor, set);
                return processor;
            }));
    }
}
