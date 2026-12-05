package com.coolfreeze23.vbparity.fdata.worldgen;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.levelgen.flat.FlatLayerInfo;

/**
 * FIN-WORLDGEN-03 (flat layers). The current game reads a superflat layer's {@code block} with a required registry
 * codec: a missing or unknown block is an error. 1.21.1 turns both into air. Switch {@code native_flat_layer_block}.
 */
public record StrictFlatLayer(Codec<FlatLayerInfo> legacy) implements Codec<FlatLayerInfo> {
    public static Codec<FlatLayerInfo> wrap(Codec<FlatLayerInfo> legacy) {
        return legacy instanceof StrictFlatLayer ? legacy : new StrictFlatLayer(legacy);
    }

    @Override
    public <T> DataResult<Pair<FlatLayerInfo, T>> decode(DynamicOps<T> ops, T input) {
        if (ParityConfig.on(ParityConfig.NATIVE_FLAT_LAYER_BLOCK)) {
            DataResult<String> block = ops.getMap(input).flatMap(map -> {
                T value = map.get("block");
                return value == null ? DataResult.error(() -> "No key block in " + input) : ops.getStringValue(value);
            });
            if (block.error().isPresent()) {
                return DataResult.error(() -> block.error().get().message());
            }
            ResourceLocation id = ResourceLocation.tryParse(block.getOrThrow());
            if (id == null || !BuiltInRegistries.BLOCK.containsKey(id)) {
                return DataResult.error(() -> "Unknown registry key in ResourceKey[minecraft:root / minecraft:block]: " + block.getOrThrow());
            }
        }
        return this.legacy.decode(ops, input);
    }

    @Override
    public <T> DataResult<T> encode(FlatLayerInfo input, DynamicOps<T> ops, T prefix) {
        return this.legacy.encode(input, ops, prefix);
    }
}
