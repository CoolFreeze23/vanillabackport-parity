package com.coolfreeze23.vbparity.sweep.sys;

import com.blackgear.vanillabackport.common.level.worldgen.features.SpeleothemClusterConfiguration;
import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.Dynamic;
import com.mojang.serialization.DynamicOps;

/**
 * VB {@code speleothem_cluster} configuration codec that also decodes the current game's field names; VB's own names
 * win when both are given, and encoding keeps VB's names.
 */
public final class SpeleothemFieldNamesCodec implements Codec<SpeleothemClusterConfiguration> {
    private static final String[][] NATIVE_TO_VB = {
        {"chance_of_speleothem_at_max_distance_from_center", "chance_of_speleothem_column_at_max_distance_from_center"},
        {"max_distance_from_edge_affecting_chance_of_speleothem", "max_distance_from_edge_affecting_chance_of_speleothem_column"},
    };

    private final Codec<SpeleothemClusterConfiguration> original;

    public SpeleothemFieldNamesCodec(Codec<SpeleothemClusterConfiguration> original) {
        this.original = original;
    }

    @Override
    public <T> DataResult<Pair<SpeleothemClusterConfiguration, T>> decode(DynamicOps<T> ops, T input) {
        Dynamic<T> dynamic = new Dynamic<>(ops, input);
        for (String[] names : NATIVE_TO_VB) {
            var nativeValue = dynamic.get(names[0]).result();
            if (nativeValue.isPresent()) {
                if (dynamic.get(names[1]).result().isEmpty()) {
                    dynamic = dynamic.set(names[1], nativeValue.get());
                }
                dynamic = dynamic.remove(names[0]);
            }
        }
        return this.original.decode(ops, dynamic.getValue());
    }

    @Override
    public <T> DataResult<T> encode(SpeleothemClusterConfiguration input, DynamicOps<T> ops, T prefix) {
        return this.original.encode(input, ops, prefix);
    }

    @Override
    public String toString() {
        return this.original.toString();
    }
}
