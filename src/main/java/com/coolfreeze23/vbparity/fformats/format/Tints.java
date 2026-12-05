package com.coolfreeze23.vbparity.fformats.format;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.ints.IntList;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.FastColor;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.item.component.FireworkExplosion;
import net.minecraft.world.item.component.MapItemColor;
import net.minecraft.world.level.GrassColor;
import net.minecraft.world.scores.Team;

/** Port of the current game's ItemTintSources (the "tints" of a minecraft:model item model). */
public final class Tints {
    public interface Tint {
        int calculate(ItemStack stack, @Nullable LivingEntity owner);

        MapCodec<? extends Tint> type();
    }

    private static final FfCodecs.IdMapper<MapCodec<? extends Tint>> IDS = new FfCodecs.IdMapper<>();
    public static final Codec<Tint> CODEC;

    private Tints() {
    }

    public record Constant(int value) implements Tint {
        static final MapCodec<Constant> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            FfCodecs.RGB_COLOR.fieldOf("value").forGetter(Constant::value)).apply(i, Constant::new));

        public Constant(int value) {
            this.value = FastColor.ARGB32.opaque(value);
        }

        @Override
        public int calculate(ItemStack stack, @Nullable LivingEntity owner) {
            return this.value;
        }

        @Override
        public MapCodec<Constant> type() {
            return CODEC;
        }
    }

    public record CustomModelDataColor(int index, int defaultColor) implements Tint {
        static final MapCodec<CustomModelDataColor> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf("index", 0).forGetter(CustomModelDataColor::index),
            FfCodecs.RGB_COLOR.fieldOf("default").forGetter(CustomModelDataColor::defaultColor)).apply(i, CustomModelDataColor::new));

        @Override
        public int calculate(ItemStack stack, @Nullable LivingEntity owner) {
            Integer value = ModelData.color(stack, this.index);
            return FastColor.ARGB32.opaque(value != null ? value : this.defaultColor);
        }

        @Override
        public MapCodec<CustomModelDataColor> type() {
            return CODEC;
        }
    }

    public record Dye(int defaultColor) implements Tint {
        static final MapCodec<Dye> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            FfCodecs.RGB_COLOR.fieldOf("default").forGetter(Dye::defaultColor)).apply(i, Dye::new));

        @Override
        public int calculate(ItemStack stack, @Nullable LivingEntity owner) {
            return DyedItemColor.getOrDefault(stack, this.defaultColor);
        }

        @Override
        public MapCodec<Dye> type() {
            return CODEC;
        }
    }

    public record Firework(int defaultColor) implements Tint {
        static final MapCodec<Firework> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            FfCodecs.RGB_COLOR.fieldOf("default").forGetter(Firework::defaultColor)).apply(i, Firework::new));

        @Override
        public int calculate(ItemStack stack, @Nullable LivingEntity owner) {
            FireworkExplosion explosion = stack.get(DataComponents.FIREWORK_EXPLOSION);
            IntList colors = explosion != null ? explosion.colors() : IntList.of();
            int n = colors.size();
            if (n == 0) {
                return this.defaultColor;
            }
            if (n == 1) {
                return FastColor.ARGB32.opaque(colors.getInt(0));
            }
            int r = 0;
            int g = 0;
            int b = 0;
            for (int i = 0; i < n; i++) {
                int color = colors.getInt(i);
                r += FastColor.ARGB32.red(color);
                g += FastColor.ARGB32.green(color);
                b += FastColor.ARGB32.blue(color);
            }
            return FastColor.ARGB32.color(r / n, g / n, b / n);
        }

        @Override
        public MapCodec<Firework> type() {
            return CODEC;
        }
    }

    public record Grass(float temperature, float downfall) implements Tint {
        static final MapCodec<Grass> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            FfCodecs.floatRange(0.0F, 1.0F).fieldOf("temperature").forGetter(Grass::temperature),
            FfCodecs.floatRange(0.0F, 1.0F).fieldOf("downfall").forGetter(Grass::downfall)).apply(i, Grass::new));

        @Override
        public int calculate(ItemStack stack, @Nullable LivingEntity owner) {
            return GrassColor.get(this.temperature, this.downfall);
        }

        @Override
        public MapCodec<Grass> type() {
            return CODEC;
        }
    }

    public record MapColor(int defaultColor) implements Tint {
        static final MapCodec<MapColor> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            FfCodecs.RGB_COLOR.fieldOf("default").forGetter(MapColor::defaultColor)).apply(i, MapColor::new));

        @Override
        public int calculate(ItemStack stack, @Nullable LivingEntity owner) {
            MapItemColor color = stack.get(DataComponents.MAP_COLOR);
            return FastColor.ARGB32.opaque(color != null ? color.rgb() : this.defaultColor);
        }

        @Override
        public MapCodec<MapColor> type() {
            return CODEC;
        }
    }

    public record Potion(int defaultColor) implements Tint {
        static final MapCodec<Potion> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            FfCodecs.RGB_COLOR.fieldOf("default").forGetter(Potion::defaultColor)).apply(i, Potion::new));

        @Override
        public int calculate(ItemStack stack, @Nullable LivingEntity owner) {
            PotionContents contents = stack.get(DataComponents.POTION_CONTENTS);
            if (contents == null) {
                return FastColor.ARGB32.opaque(this.defaultColor);
            }
            int color = contents.customColor().isPresent() ? contents.customColor().get()
                : PotionContents.getColorOptional(contents.getAllEffects()).orElse(this.defaultColor);
            return FastColor.ARGB32.opaque(color);
        }

        @Override
        public MapCodec<Potion> type() {
            return CODEC;
        }
    }

    public record TeamColor(int defaultColor) implements Tint {
        static final MapCodec<TeamColor> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            FfCodecs.RGB_COLOR.fieldOf("default").forGetter(TeamColor::defaultColor)).apply(i, TeamColor::new));

        @Override
        public int calculate(ItemStack stack, @Nullable LivingEntity owner) {
            if (owner != null) {
                Team team = owner.getTeam();
                if (team != null) {
                    ChatFormatting color = team.getColor();
                    // native Team.getColor() is empty for RESET; colour-less formats have no value either
                    if (color != ChatFormatting.RESET && color.getColor() != null) {
                        return FastColor.ARGB32.opaque(color.getColor());
                    }
                }
            }
            return FastColor.ARGB32.opaque(this.defaultColor);
        }

        @Override
        public MapCodec<TeamColor> type() {
            return CODEC;
        }
    }

    static {
        IDS.put("custom_model_data", CustomModelDataColor.CODEC)
            .put("constant", Constant.CODEC)
            .put("dye", Dye.CODEC)
            .put("grass", Grass.CODEC)
            .put("firework", Firework.CODEC)
            .put("potion", Potion.CODEC)
            .put("map_color", MapColor.CODEC)
            .put("team", TeamColor.CODEC);
        CODEC = IDS.codec().dispatch(Tint::type, c -> c);
    }
}
