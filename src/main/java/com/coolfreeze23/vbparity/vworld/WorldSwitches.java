package com.coolfreeze23.vbparity.vworld;

import com.blackgear.vanillabackport.common.level.recipes.RecipeStrategy;
import com.blackgear.vanillabackport.core.VanillaBackport;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.BooleanSupplier;
import net.neoforged.neoforge.common.ModConfigSpec;

/** The world slice's switches by name, for data conditions and built-in packs. */
public final class WorldSwitches {
    public static final Map<String, BooleanSupplier> BY_NAME = new LinkedHashMap<>();
    public static final Codec<String> NAME_CODEC = Codec.STRING.validate(
        n -> BY_NAME.containsKey(n) ? DataResult.success(n) : DataResult.error(() -> "unknown vbparity world switch " + n));

    static {
        put("native_trial_chambers", ParityConfig.NATIVE_TRIAL_CHAMBERS);
        put("native_chest_loot", ParityConfig.NATIVE_CHEST_LOOT);
        put("native_name_tag_recipe", ParityConfig.NATIVE_NAME_TAG_RECIPE);
        put("native_horse_carrots", ParityConfig.NATIVE_HORSE_CARROTS);
        put("native_large_dripstone", ParityConfig.NATIVE_LARGE_DRIPSTONE);
        put("native_stronghold_bias", ParityConfig.NATIVE_STRONGHOLD_BIAS);
        put("native_power_frost_walker", ParityConfig.NATIVE_POWER_FROST_WALKER);
        put("native_damage_types", ParityConfig.NATIVE_DAMAGE_TYPES);
        put("native_skull_names", ParityConfig.NATIVE_SKULL_NAMES);
        put("native_stonecutting", ParityConfig.NATIVE_STONECUTTING);
        put("native_recipe_book", ParityConfig.NATIVE_RECIPE_BOOK);
        put("native_structure_templates", ParityConfig.NATIVE_STRUCTURE_TEMPLATES);
        BY_NAME.put("native_lodestone_advancement",
            () -> on(ParityConfig.NATIVE_LODESTONE_ADVANCEMENT) && vbRecipe(() -> VanillaBackport.COMMON_CONFIG.lodestoneRecipe.get()));
        /* Saddles leave the chests only where they are craftable (VB's saddle recipe). */
        BY_NAME.put("native_chest_loot_name_tag", () -> on(ParityConfig.NATIVE_CHEST_LOOT) && on(ParityConfig.NATIVE_NAME_TAG_RECIPE));
        BY_NAME.put("native_chest_loot_saddle",
            () -> on(ParityConfig.NATIVE_CHEST_LOOT) && vbRecipe(() -> VanillaBackport.COMMON_CONFIG.saddleRecipe.get()));
    }

    private WorldSwitches() {
    }

    private static void put(String name, ModConfigSpec.BooleanValue value) {
        BY_NAME.put(name, () -> on(value));
    }

    /** The switch, or its default while the config is not loaded yet (pack finders, early data loads). */
    public static boolean on(ModConfigSpec.BooleanValue value) {
        return ParityConfig.SPEC.isLoaded() ? value.get() : value.getDefault();
    }

    public static boolean on(String name) {
        BooleanSupplier s = BY_NAME.get(name);
        return s != null && s.getAsBoolean();
    }

    private static boolean vbRecipe(java.util.function.Supplier<RecipeStrategy> strategy) {
        try {
            return strategy.get() != RecipeStrategy.IGNORE;
        } catch (RuntimeException notLoaded) {
            return true;
        }
    }
}
