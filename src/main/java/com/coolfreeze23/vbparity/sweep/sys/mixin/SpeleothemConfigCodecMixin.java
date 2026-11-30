package com.coolfreeze23.vbparity.sweep.sys.mixin;

import com.blackgear.vanillabackport.common.level.worldgen.features.SpeleothemClusterConfiguration;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.Dynamic;
import com.mojang.serialization.DynamicOps;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * p2-worldgen speleothem field names: VB's {@code speleothem_cluster} configuration also decodes the current game's field
 * names ({@code chance_of_speleothem_at_max_distance_from_center},
 * {@code max_distance_from_edge_affecting_chance_of_speleothem}; 26.2 {@code SpeleothemClusterConfiguration}), so a
 * native datapack's {@code dripstone_cluster} / {@code sulfur_spike_cluster} loads. VB's own names keep working and win
 * when both are given; encoding keeps VB's names. {@code replaceable_blocks} accepts a {@code #tag} in both; a native
 * direct block list cannot be represented, because VB's feature reads a block tag.
 */
@Mixin(SpeleothemClusterConfiguration.class)
public abstract class SpeleothemConfigCodecMixin {
    @Unique
    private static final String[][] vbp$NATIVE_TO_VB = {
        {"chance_of_speleothem_at_max_distance_from_center", "chance_of_speleothem_column_at_max_distance_from_center"},
        {"max_distance_from_edge_affecting_chance_of_speleothem", "max_distance_from_edge_affecting_chance_of_speleothem_column"},
    };

    @ModifyExpressionValue(method = "<clinit>", at = @At(value = "INVOKE",
        target = "Lcom/mojang/serialization/codecs/RecordCodecBuilder;create(Ljava/util/function/Function;)Lcom/mojang/serialization/Codec;",
        remap = false))
    private static Codec<SpeleothemClusterConfiguration> vbp$nativeFieldNames(Codec<SpeleothemClusterConfiguration> original) {
        return new Codec<>() {
            @Override
            public <T> DataResult<Pair<SpeleothemClusterConfiguration, T>> decode(DynamicOps<T> ops, T input) {
                Dynamic<T> dynamic = new Dynamic<>(ops, input);
                for (String[] names : vbp$NATIVE_TO_VB) {
                    var nativeValue = dynamic.get(names[0]).result();
                    if (nativeValue.isPresent()) {
                        if (dynamic.get(names[1]).result().isEmpty()) {
                            dynamic = dynamic.set(names[1], nativeValue.get());
                        }
                        dynamic = dynamic.remove(names[0]);
                    }
                }
                return original.decode(ops, dynamic.getValue());
            }

            @Override
            public <T> DataResult<T> encode(SpeleothemClusterConfiguration input, DynamicOps<T> ops, T prefix) {
                return original.encode(input, ops, prefix);
            }

            @Override
            public String toString() {
                return original.toString();
            }
        };
    }
}
