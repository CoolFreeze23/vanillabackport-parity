package com.coolfreeze23.vbparity.fformats.format;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.StringRepresentable;

/** Port of the current game's EquipmentClientInfo: the contents of {@code assets/<namespace>/equipment/<id>.json}. */
public record EquipmentInfo(Map<LayerType, List<Layer>> layers) {
    private static final Codec<List<Layer>> LAYER_LIST = FfCodecs.nonEmptyList(Layer.CODEC.listOf());
    public static final Codec<EquipmentInfo> CODEC = RecordCodecBuilder.create(i -> i.group(
        FfCodecs.nonEmptyMap(Codec.unboundedMap(LayerType.CODEC, LAYER_LIST)).fieldOf("layers").forGetter(EquipmentInfo::layers))
        .apply(i, EquipmentInfo::new));

    public List<Layer> getLayers(LayerType type) {
        return this.layers.getOrDefault(type, List.of());
    }

    public record Dyeable(Optional<Integer> colorWhenUndyed) {
        public static final Codec<Dyeable> CODEC = RecordCodecBuilder.create(i -> i.group(
            FfCodecs.RGB_COLOR.optionalFieldOf("color_when_undyed").forGetter(Dyeable::colorWhenUndyed)).apply(i, Dyeable::new));
    }

    public record Layer(ResourceLocation textureId, Optional<Dyeable> dyeable, boolean usePlayerTexture) {
        public static final Codec<Layer> CODEC = RecordCodecBuilder.create(i -> i.group(
            ResourceLocation.CODEC.fieldOf("texture").forGetter(Layer::textureId),
            Dyeable.CODEC.optionalFieldOf("dyeable").forGetter(Layer::dyeable),
            Codec.BOOL.optionalFieldOf("use_player_texture", false).forGetter(Layer::usePlayerTexture)).apply(i, Layer::new));

        public ResourceLocation textureLocation(LayerType type) {
            return this.textureId.withPath(path -> "textures/entity/equipment/" + type.getSerializedName() + "/" + path + ".png");
        }

        /** Native EquipmentLayerRenderer.getColorForLayer: 0 draws nothing. */
        public int color(int dyeColor) {
            if (this.dyeable.isPresent()) {
                int undyed = this.dyeable.get().colorWhenUndyed().map(FastColor.ARGB32::opaque).orElse(0);
                return dyeColor != 0 ? dyeColor : undyed;
            }
            return -1;
        }
    }

    public enum LayerType implements StringRepresentable {
        HUMANOID("humanoid"),
        HUMANOID_LEGGINGS("humanoid_leggings"),
        HUMANOID_BABY("humanoid_baby"),
        WINGS("wings"),
        WOLF_BODY("wolf_body"),
        HORSE_BODY("horse_body"),
        LLAMA_BODY("llama_body"),
        PIG_SADDLE("pig_saddle"),
        STRIDER_SADDLE("strider_saddle"),
        CAMEL_SADDLE("camel_saddle"),
        CAMEL_HUSK_SADDLE("camel_husk_saddle"),
        HORSE_SADDLE("horse_saddle"),
        DONKEY_SADDLE("donkey_saddle"),
        MULE_SADDLE("mule_saddle"),
        ZOMBIE_HORSE_SADDLE("zombie_horse_saddle"),
        SKELETON_HORSE_SADDLE("skeleton_horse_saddle"),
        HAPPY_GHAST_BODY("happy_ghast_body"),
        NAUTILUS_SADDLE("nautilus_saddle"),
        NAUTILUS_BODY("nautilus_body");

        public static final Codec<LayerType> CODEC = StringRepresentable.fromEnum(LayerType::values);
        private final String id;

        LayerType(String id) {
            this.id = id;
        }

        @Override
        public String getSerializedName() {
            return this.id;
        }
    }
}
