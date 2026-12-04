package com.coolfreeze23.vbparity.sweep.sys.mixin;

import com.coolfreeze23.vbparity.sweep.sys.SpeleothemFieldNamesCodec;
import com.blackgear.vanillabackport.common.level.worldgen.features.SpeleothemClusterConfiguration;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.serialization.Codec;
import org.spongepowered.asm.mixin.Mixin;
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
    @ModifyExpressionValue(method = "<clinit>", at = @At(value = "INVOKE",
        target = "Lcom/mojang/serialization/codecs/RecordCodecBuilder;create(Ljava/util/function/Function;)Lcom/mojang/serialization/Codec;",
        remap = false))
    private static Codec<SpeleothemClusterConfiguration> vbp$nativeFieldNames(Codec<SpeleothemClusterConfiguration> original) {
        return new SpeleothemFieldNamesCodec(original);
    }
}
