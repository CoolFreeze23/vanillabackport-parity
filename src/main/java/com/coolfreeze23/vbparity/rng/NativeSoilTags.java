package com.coolfreeze23.vbparity.rng;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;

/**
 * The #dirt split (native_vanilla_tags). 26.2 shrank #minecraft:dirt to dirt, coarse dirt and rooted dirt, and its code
 * reads purpose-made tags instead. The built-in pack {@code resourcepacks/native_vanilla_tags} carries those tags; the
 * rng mixins point the 1.21.1 readers of #dirt at the tag native reads there:
 * <ul>
 * <li>BushBlock.mayPlaceOn (flowers, saplings, grass, berries...): native VegetationBlock, {@code #supports_vegetation};</li>
 * <li>StemBlock fruit placement: {@code #supports_pumpkin_stem_fruit} / {@code #supports_melon_stem_fruit}, both
 * {@code #supports_stem_fruit};</li>
 * <li>SugarCaneBlock.canSurvive: {@code #supports_sugar_cane};</li>
 * <li>TrunkPlacer (dirt under a growing trunk): native's rule {@code not #cannot_replace_below_tree_trunk -> dirt};</li>
 * <li>AlterGroundDecorator (podzol around giant spruces): {@code #beneath_tree_podzol_replaceable};</li>
 * <li>Feature.isDirt for every other caller (mods), and VB's leaf litter tree-base check: {@code #substrate_overworld},
 * the old meaning of #dirt.</li>
 * </ul>
 */
public final class NativeSoilTags {
    public static final TagKey<Block> SUPPORTS_VEGETATION = tag("supports_vegetation");
    public static final TagKey<Block> SUPPORTS_STEM_FRUIT = tag("supports_stem_fruit");
    public static final TagKey<Block> SUPPORTS_SUGAR_CANE = tag("supports_sugar_cane");
    public static final TagKey<Block> CANNOT_REPLACE_BELOW_TREE_TRUNK = tag("cannot_replace_below_tree_trunk");
    public static final TagKey<Block> BENEATH_TREE_PODZOL_REPLACEABLE = tag("beneath_tree_podzol_replaceable");
    public static final TagKey<Block> SUBSTRATE_OVERWORLD = tag("substrate_overworld");

    private NativeSoilTags() {
    }

    public static boolean on() {
        return ParityConfig.NATIVE_VANILLA_TAGS.get();
    }

    private static TagKey<Block> tag(String name) {
        return TagKey.create(Registries.BLOCK, ResourceLocation.withDefaultNamespace(name));
    }
}
