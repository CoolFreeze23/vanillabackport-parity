package com.coolfreeze23.vbparity.vworld;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.neoforged.neoforge.common.world.BiomeModifier;
import net.neoforged.neoforge.common.world.ModifiableBiomeInfo;

/**
 * WORLD-10: the 26.2 vegetation lists drop sugar cane from deep dark, dripstone caves, grove and snowy slopes and the
 * pumpkin patch from mushroom fields, and the meadow uses {@code patch_grass_meadow} (16 tries per noise count; 1.21.1's
 * plains grass has 32) in place of {@code patch_grass_plain}, at the same list position. Only these exact ids in these
 * biomes are touched, so other mods' features stay where they are. Read when the server's biomes are built (world load).
 */
public record NativeVegetationLists(Holder<PlacedFeature> meadowGrass) implements BiomeModifier {
    public static final MapCodec<NativeVegetationLists> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
        PlacedFeature.CODEC.fieldOf("meadow_grass").forGetter(NativeVegetationLists::meadowGrass)
    ).apply(i, NativeVegetationLists::new));

    public static final Map<String, Set<String>> REMOVED = Map.of(
        "minecraft:deep_dark", Set.of("minecraft:patch_sugar_cane"),
        "minecraft:dripstone_caves", Set.of("minecraft:patch_sugar_cane"),
        "minecraft:grove", Set.of("minecraft:patch_sugar_cane"),
        "minecraft:snowy_slopes", Set.of("minecraft:patch_sugar_cane"),
        "minecraft:mushroom_fields", Set.of("minecraft:patch_pumpkin"));

    @Override
    public void modify(Holder<Biome> biome, Phase phase, ModifiableBiomeInfo.BiomeInfo.Builder builder) {
        if (phase != Phase.REMOVE || !WorldSwitches.on(ParityConfig.NATIVE_VEGETATION_LISTS)) {
            return;
        }
        String id = biome.unwrapKey().map(k -> k.location().toString()).orElse("");
        List<Holder<PlacedFeature>> list = builder.getGenerationSettings().getFeatures(GenerationStep.Decoration.VEGETAL_DECORATION);
        Set<String> removed = REMOVED.get(id);
        if (removed != null) {
            list.removeIf(h -> removed.contains(key(h)));
        }
        if (id.equals("minecraft:meadow")) {
            list.replaceAll(h -> key(h).equals("minecraft:patch_grass_plain") ? this.meadowGrass : h);
        }
    }

    static String key(Holder<PlacedFeature> h) {
        return h.unwrapKey().map(k -> k.location().toString()).orElse("");
    }

    @Override
    public MapCodec<? extends BiomeModifier> codec() {
        return CODEC;
    }
}
