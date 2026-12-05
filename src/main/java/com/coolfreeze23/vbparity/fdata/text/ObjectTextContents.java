package com.coolfreeze23.vbparity.fdata.text;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.MapLike;
import com.mojang.serialization.RecordBuilder;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import java.util.stream.Stream;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentContents;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.component.ResolvableProfile;
import org.jetbrains.annotations.Nullable;

/**
 * FIN-SERVER-14. The current game's object text component ({@code {"object":"atlas","sprite":…}} and
 * {@code {"object":"player","player":…}}) with its optional {@code fallback}. It loads and saves in the native format;
 * the plain text is the fallback (or the native default fallback, {@code [sprite]} / {@code [name head]}). A client with
 * this add-on draws the sprite or head inline ({@code rem/text/ObjectTextRender}); elsewhere the styled text is the
 * fallback too.
 */
public record ObjectTextContents(Info contents, Optional<Component> fallback) implements ComponentContents {
    public static final ResourceLocation DEFAULT_ATLAS = ResourceLocation.withDefaultNamespace("blocks");

    /** What the object shows: an atlas sprite or a player head. */
    public sealed interface Info permits AtlasSprite, PlayerSprite {
        String kind();

        String defaultFallback();
    }

    public record AtlasSprite(ResourceLocation atlas, ResourceLocation sprite) implements Info {
        static final MapCodec<AtlasSprite> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            ResourceLocation.CODEC.optionalFieldOf("atlas", DEFAULT_ATLAS).forGetter(AtlasSprite::atlas),
            ResourceLocation.CODEC.fieldOf("sprite").forGetter(AtlasSprite::sprite)
        ).apply(i, AtlasSprite::new));

        @Override
        public String kind() {
            return "atlas";
        }

        private static String shortName(ResourceLocation id) {
            return id.getNamespace().equals("minecraft") ? id.getPath() : id.toString();
        }

        @Override
        public String defaultFallback() {
            String name = shortName(this.sprite);
            return this.atlas.equals(DEFAULT_ATLAS) ? "[" + name + "]" : "[" + name + "@" + shortName(this.atlas) + "]";
        }
    }

    public record PlayerSprite(ResolvableProfile player, boolean hat) implements Info {
        static final MapCodec<PlayerSprite> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            ResolvableProfile.CODEC.fieldOf("player").forGetter(PlayerSprite::player),
            Codec.BOOL.optionalFieldOf("hat", true).forGetter(PlayerSprite::hat)
        ).apply(i, PlayerSprite::new));

        @Override
        public String kind() {
            return "player";
        }

        @Override
        public String defaultFallback() {
            return this.player.name().map(name -> "[" + name + " head]").orElse("[unknown player head]");
        }
    }

    /** Native ObjectInfos.CODEC: typed by {@code object}, or the first kind whose fields match. */
    static final MapCodec<Info> INFO_CODEC = new InfoCodec();

    public static final MapCodec<ObjectTextContents> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
        INFO_CODEC.forGetter(ObjectTextContents::contents),
        Codec.lazyInitialized(() -> ComponentSerialization.CODEC).optionalFieldOf("fallback").forGetter(ObjectTextContents::fallback)
    ).apply(i, ObjectTextContents::new));

    public static final ComponentContents.Type<ObjectTextContents> TYPE = new ComponentContents.Type<>(MAP_CODEC, "object");

    @Override
    public ComponentContents.Type<?> type() {
        return TYPE;
    }

    @Override
    public MutableComponent resolve(@Nullable CommandSourceStack source, @Nullable Entity entity, int recursionDepth) throws CommandSyntaxException {
        Optional<MutableComponent> resolved = ComponentUtils.updateForEntity(source, this.fallback, entity, recursionDepth);
        return MutableComponent.create(new ObjectTextContents(this.contents, resolved.map(c -> (Component) c)));
    }

    @Override
    public <T> Optional<T> visit(FormattedText.ContentConsumer<T> output) {
        return this.fallback.isPresent() ? this.fallback.get().visit(output) : output.accept(this.contents.defaultFallback());
    }

    @Override
    public <T> Optional<T> visit(FormattedText.StyledContentConsumer<T> output, Style style) {
        ResourceLocation font = com.coolfreeze23.vbparity.rem.text.ObjectTextRender.fontFor(this.contents);
        if (font != null) {
            // FIN-SERVER-14 (client): native draws the object as one placeholder glyph in the object's font.
            return output.accept(style.withFont(font), com.coolfreeze23.vbparity.rem.text.ObjectTextRender.PLACEHOLDER);
        }
        return this.fallback.isPresent() ? this.fallback.get().visit(output, style) : output.accept(style, this.contents.defaultFallback());
    }

    @Override
    public String toString() {
        return "object{" + this.contents + ", fallback=" + this.fallback + "}";
    }

    private static final class InfoCodec extends MapCodec<Info> {
        @Override
        public <T> Stream<T> keys(DynamicOps<T> ops) {
            return Stream.concat(Stream.of(ops.createString("object")),
                Stream.concat(AtlasSprite.MAP_CODEC.keys(ops), PlayerSprite.MAP_CODEC.keys(ops))).distinct();
        }

        @Override
        public <T> DataResult<Info> decode(DynamicOps<T> ops, MapLike<T> input) {
            T kind = input.get("object");
            if (kind != null) {
                return ops.getStringValue(kind).flatMap(name -> switch (name) {
                    case "atlas" -> AtlasSprite.MAP_CODEC.decode(ops, input).map(i -> (Info) i);
                    case "player" -> PlayerSprite.MAP_CODEC.decode(ops, input).map(i -> (Info) i);
                    default -> DataResult.<Info>error(() -> "Unknown object type: " + name);
                });
            }
            DataResult<AtlasSprite> atlas = AtlasSprite.MAP_CODEC.decode(ops, input);
            if (atlas.result().isPresent()) {
                return atlas.map(i -> (Info) i);
            }
            DataResult<PlayerSprite> player = PlayerSprite.MAP_CODEC.decode(ops, input);
            if (player.result().isPresent()) {
                return player.map(i -> (Info) i);
            }
            return DataResult.error(() -> "No matching codec found");
        }

        @Override
        public <T> RecordBuilder<T> encode(Info input, DynamicOps<T> ops, RecordBuilder<T> prefix) {
            if (input instanceof AtlasSprite atlas) {
                return AtlasSprite.MAP_CODEC.encode(atlas, ops, prefix.add("object", ops.createString("atlas")));
            }
            return PlayerSprite.MAP_CODEC.encode((PlayerSprite) input, ops, prefix.add("object", ops.createString("player")));
        }
    }
}
