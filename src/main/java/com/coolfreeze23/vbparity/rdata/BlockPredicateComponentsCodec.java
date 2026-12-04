package com.coolfreeze23.vbparity.rdata;

import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.Dynamic;
import com.mojang.serialization.DynamicOps;
import java.util.Map;
import net.minecraft.advancements.critereon.BlockPredicate;
import net.minecraft.advancements.critereon.ItemSubPredicate;
import net.minecraft.core.component.DataComponentPredicate;

/**
 * DATA-A07 (5): block predicate codec that also reads native {@code components} (exact) and {@code predicates}
 * (partial) and keeps them in {@link NativePredicateExtras#BLOCK}; encoding stays the 1.21.1 one.
 */
public final class BlockPredicateComponentsCodec implements Codec<BlockPredicate> {
    private final Codec<BlockPredicate> base;
    private final Codec<Map<ItemSubPredicate.Type<?>, ItemSubPredicate>> partialCodec;

    public BlockPredicateComponentsCodec(Codec<BlockPredicate> base) {
        this.base = base;
        this.partialCodec = NativePredicateExtras.subPredicates(ItemSubPredicate.CODEC);
    }

    @Override
    public <T> DataResult<Pair<BlockPredicate, T>> decode(DynamicOps<T> ops, T input) {
        Dynamic<T> dynamic = new Dynamic<>(ops, input);
        var components = dynamic.get("components").result();
        var predicates = dynamic.get("predicates").result();
        if (components.isEmpty() && predicates.isEmpty()) {
            return this.base.decode(ops, input);
        }
        DataResult<DataComponentPredicate> exact = components.map(c -> DataComponentPredicate.CODEC.parse(c))
            .orElse(DataResult.success(DataComponentPredicate.EMPTY));
        DataResult<Map<ItemSubPredicate.Type<?>, ItemSubPredicate>> partial = predicates.map(p -> this.partialCodec.parse(p))
            .orElse(DataResult.success(Map.of()));
        return this.base.decode(ops, input).flatMap(pair -> exact.flatMap(e -> partial.map(p -> {
            NativePredicateExtras.BLOCK.put(pair.getFirst(), new NativePredicateExtras.BlockComponents(e, p));
            return pair;
        })));
    }

    @Override
    public <T> DataResult<T> encode(BlockPredicate input, DynamicOps<T> ops, T prefix) {
        return this.base.encode(input, ops, prefix);
    }
}
