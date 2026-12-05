package com.coolfreeze23.vbparity.fformats.format;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.SkullBlock;
import net.minecraft.world.level.block.state.properties.ChestType;

/**
 * Port of the current game's SpecialModelRenderers codecs (the "model" of a minecraft:special item model). These records
 * only hold the data; the client draws them (fformats.client.SpecialRenderers).
 */
public final class Specials {
    public interface Special {
        MapCodec<? extends Special> type();

        /** Native SpecialModelRenderer.extractArgument. */
        @Nullable
        default Object extractArgument(ItemStack stack) {
            return null;
        }
    }

    private static final FfCodecs.IdMapper<MapCodec<? extends Special>> IDS = new FfCodecs.IdMapper<>();
    public static final Codec<Special> CODEC;

    private Specials() {
    }

    public record Bell() implements Special {
        static final MapCodec<Bell> CODEC = MapCodec.unit(new Bell());

        @Override
        public MapCodec<Bell> type() {
            return CODEC;
        }
    }

    /** Native BannerBlock.AttachmentType. */
    public enum Attachment implements StringRepresentable {
        WALL("wall"),
        GROUND("ground");

        public static final Codec<Attachment> CODEC = StringRepresentable.fromEnum(Attachment::values);
        private final String name;

        Attachment(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return this.name;
        }
    }

    public record Banner(DyeColor color, Attachment attachment) implements Special {
        static final MapCodec<Banner> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            DyeColor.CODEC.fieldOf("color").forGetter(Banner::color),
            Attachment.CODEC.optionalFieldOf("attachment", Attachment.GROUND).forGetter(Banner::attachment)).apply(i, Banner::new));

        @Override
        public Object extractArgument(ItemStack stack) {
            return stack.get(DataComponents.BANNER_PATTERNS);
        }

        @Override
        public MapCodec<Banner> type() {
            return CODEC;
        }
    }

    public record Book(float openAngle, float page1, float page2) implements Special {
        static final MapCodec<Book> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.FLOAT.fieldOf("open_angle").forGetter(Book::openAngle),
            Codec.FLOAT.fieldOf("page1").forGetter(Book::page1),
            Codec.FLOAT.fieldOf("page2").forGetter(Book::page2)).apply(i, Book::new));

        @Override
        public MapCodec<Book> type() {
            return CODEC;
        }
    }

    public record Conduit() implements Special {
        static final MapCodec<Conduit> CODEC = MapCodec.unit(new Conduit());

        @Override
        public MapCodec<Conduit> type() {
            return CODEC;
        }
    }

    public record Chest(ResourceLocation texture, float openness, ChestType chestType) implements Special {
        static final Codec<ChestType> CHEST_TYPE = StringRepresentable.fromEnum(ChestType::values);
        static final MapCodec<Chest> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            ResourceLocation.CODEC.fieldOf("texture").forGetter(Chest::texture),
            Codec.FLOAT.optionalFieldOf("openness", 0.0F).forGetter(Chest::openness),
            CHEST_TYPE.optionalFieldOf("chest_type", ChestType.SINGLE).forGetter(Chest::chestType)).apply(i, Chest::new));

        @Override
        public MapCodec<Chest> type() {
            return CODEC;
        }
    }

    /** Native CopperGolemStatueBlock.Pose. */
    public enum StatuePose implements StringRepresentable {
        STANDING("standing"),
        SITTING("sitting"),
        RUNNING("running"),
        STAR("star");

        public static final Codec<StatuePose> CODEC = StringRepresentable.fromEnum(StatuePose::values);
        private final String name;

        StatuePose(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return this.name;
        }
    }

    public record CopperGolemStatue(ResourceLocation texture, StatuePose pose) implements Special {
        static final MapCodec<CopperGolemStatue> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            ResourceLocation.CODEC.fieldOf("texture").forGetter(CopperGolemStatue::texture),
            StatuePose.CODEC.fieldOf("pose").forGetter(CopperGolemStatue::pose)).apply(i, CopperGolemStatue::new));

        @Override
        public MapCodec<CopperGolemStatue> type() {
            return CODEC;
        }
    }

    public record Head(SkullBlock.Type kind, Optional<ResourceLocation> textureOverride, float animation) implements Special {
        static final MapCodec<Head> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            SkullBlock.Type.CODEC.fieldOf("kind").forGetter(Head::kind),
            ResourceLocation.CODEC.optionalFieldOf("texture").forGetter(Head::textureOverride),
            Codec.FLOAT.optionalFieldOf("animation", 0.0F).forGetter(Head::animation)).apply(i, Head::new));

        @Override
        public MapCodec<Head> type() {
            return CODEC;
        }
    }

    public record PlayerHead() implements Special {
        static final MapCodec<PlayerHead> CODEC = MapCodec.unit(new PlayerHead());

        @Override
        public Object extractArgument(ItemStack stack) {
            return stack.get(DataComponents.PROFILE);
        }

        @Override
        public MapCodec<PlayerHead> type() {
            return CODEC;
        }
    }

    public record ShulkerBox(ResourceLocation texture, float openness) implements Special {
        static final MapCodec<ShulkerBox> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            ResourceLocation.CODEC.fieldOf("texture").forGetter(ShulkerBox::texture),
            Codec.FLOAT.optionalFieldOf("openness", 0.0F).forGetter(ShulkerBox::openness)).apply(i, ShulkerBox::new));

        @Override
        public MapCodec<ShulkerBox> type() {
            return CODEC;
        }
    }

    public record Shield() implements Special {
        static final MapCodec<Shield> CODEC = MapCodec.unit(new Shield());

        @Override
        public Object extractArgument(ItemStack stack) {
            return stack.getComponents();
        }

        @Override
        public MapCodec<Shield> type() {
            return CODEC;
        }
    }

    public record Trident() implements Special {
        static final MapCodec<Trident> CODEC = MapCodec.unit(new Trident());

        @Override
        public MapCodec<Trident> type() {
            return CODEC;
        }
    }

    public record DecoratedPot() implements Special {
        static final MapCodec<DecoratedPot> CODEC = MapCodec.unit(new DecoratedPot());

        @Override
        public Object extractArgument(ItemStack stack) {
            return stack.get(DataComponents.POT_DECORATIONS);
        }

        @Override
        public MapCodec<DecoratedPot> type() {
            return CODEC;
        }
    }

    /** Native EndCubeSpecialRenderer.Type. */
    public enum EndEffect implements StringRepresentable {
        PORTAL("portal"),
        GATEWAY("gateway");

        public static final Codec<EndEffect> CODEC = StringRepresentable.fromEnum(EndEffect::values);
        private final String name;

        EndEffect(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return this.name;
        }
    }

    public record EndCube(EndEffect effect) implements Special {
        static final MapCodec<EndCube> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            EndEffect.CODEC.fieldOf("effect").forGetter(EndCube::effect)).apply(i, EndCube::new));

        @Override
        public MapCodec<EndCube> type() {
            return CODEC;
        }
    }

    static {
        IDS.put("bell", Bell.CODEC)
            .put("banner", Banner.CODEC)
            .put("book", Book.CODEC)
            .put("conduit", Conduit.CODEC)
            .put("chest", Chest.CODEC)
            .put("copper_golem_statue", CopperGolemStatue.CODEC)
            .put("head", Head.CODEC)
            .put("player_head", PlayerHead.CODEC)
            .put("shulker_box", ShulkerBox.CODEC)
            .put("shield", Shield.CODEC)
            .put("trident", Trident.CODEC)
            .put("decorated_pot", DecoratedPot.CODEC)
            .put("end_cube", EndCube.CODEC);
        CODEC = IDS.codec().dispatch(Special::type, c -> c);
    }
}
