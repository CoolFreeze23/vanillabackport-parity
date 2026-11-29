package com.coolfreeze23.vbparity.etrade;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Map;
import java.util.function.BooleanSupplier;
import net.neoforged.neoforge.common.conditions.ICondition;

/** {@code vbparity:parity_config}: true while the named {@link ParityConfig} switch is on (read when data loads). */
public record ParityConfigCondition(String key) implements ICondition {
    private static final Map<String, BooleanSupplier> SWITCHES = Map.ofEntries(
        Map.entry("golden_dandelion", () -> ParityConfig.GOLDEN_DANDELION.get()),
        Map.entry("native_wandering_trader", () -> ParityConfig.NATIVE_WANDERING_TRADER.get()),
        Map.entry("native_wolf_food", () -> ParityConfig.NATIVE_WOLF_FOOD.get()),
        Map.entry("native_sheep_loot", () -> ParityConfig.NATIVE_SHEEP_LOOT.get()),
        Map.entry("native_shearing_loot", () -> ParityConfig.NATIVE_SHEARING_LOOT.get()),
        Map.entry("native_mob_data", () -> ParityConfig.NATIVE_MOB_DATA.get()));

    public static final MapCodec<ParityConfigCondition> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.STRING.validate(k -> SWITCHES.containsKey(k)
                    ? com.mojang.serialization.DataResult.success(k)
                    : com.mojang.serialization.DataResult.error(() -> "unknown vbparity switch " + k))
                .fieldOf("switch").forGetter(ParityConfigCondition::key))
        .apply(i, ParityConfigCondition::new));

    @Override
    public boolean test(IContext context) {
        return SWITCHES.get(this.key).getAsBoolean();
    }

    @Override
    public MapCodec<? extends ICondition> codec() {
        return CODEC;
    }
}
