package com.coolfreeze23.vbparity.player;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.enchantment.LevelBasedValue;
import net.minecraft.world.item.enchantment.effects.EnchantmentValueEffect;

/**
 * VP-EN10: the current game's enchantment data types that 1.21.1 cannot parse: the {@code minecraft:exponent} level-based
 * value ({@code base ^ power}) and the {@code minecraft:exponential} value effect ({@code value * base ^ exponent}).
 * Registered (only if absent) by {@link PlayerParity}.
 */
public final class NativeEnchantmentTypes {
    private NativeEnchantmentTypes() {
    }

    public record Exponent(LevelBasedValue base, LevelBasedValue power) implements LevelBasedValue {
        public static final MapCodec<Exponent> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                LevelBasedValue.CODEC.fieldOf("base").forGetter(Exponent::base),
                LevelBasedValue.CODEC.fieldOf("power").forGetter(Exponent::power))
            .apply(i, Exponent::new));

        @Override
        public float calculate(int level) {
            return (float) Math.pow(this.base.calculate(level), this.power.calculate(level));
        }

        @Override
        public MapCodec<Exponent> codec() {
            return CODEC;
        }
    }

    public record ScaleExponentially(LevelBasedValue base, LevelBasedValue exponent) implements EnchantmentValueEffect {
        public static final MapCodec<ScaleExponentially> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                LevelBasedValue.CODEC.fieldOf("base").forGetter(ScaleExponentially::base),
                LevelBasedValue.CODEC.fieldOf("exponent").forGetter(ScaleExponentially::exponent))
            .apply(i, ScaleExponentially::new));

        @Override
        public float process(int level, RandomSource random, float value) {
            return (float) (value * Math.pow(this.base.calculate(level), this.exponent.calculate(level)));
        }

        @Override
        public MapCodec<ScaleExponentially> codec() {
            return CODEC;
        }
    }
}
