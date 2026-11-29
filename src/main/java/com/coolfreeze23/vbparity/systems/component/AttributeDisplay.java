package com.coolfreeze23.vbparity.systems.component;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;

/** Native 26.2 {@code ItemAttributeModifiers.Display}: {@code {type:"default"|"hidden"|"override", value:<text>}}. */
public record AttributeDisplay(Type type, Optional<Component> text) {
    public static final AttributeDisplay DEFAULT = new AttributeDisplay(Type.DEFAULT, Optional.empty());
    public static final AttributeDisplay HIDDEN = new AttributeDisplay(Type.HIDDEN, Optional.empty());
    private static final MapCodec<AttributeDisplay> OVERRIDE_CODEC = RecordCodecBuilder.mapCodec(
        i -> i.group(ComponentSerialization.CODEC.fieldOf("value").forGetter(d -> d.text.orElse(Component.empty())))
            .apply(i, c -> new AttributeDisplay(Type.OVERRIDE, Optional.of(c))));
    public static final Codec<AttributeDisplay> CODEC = Type.CODEC.dispatch("type", AttributeDisplay::type, type -> switch (type) {
        case DEFAULT -> MapCodec.unit(DEFAULT);
        case HIDDEN -> MapCodec.unit(HIDDEN);
        case OVERRIDE -> OVERRIDE_CODEC;
    });
    public static final StreamCodec<RegistryFriendlyByteBuf, AttributeDisplay> STREAM_CODEC = StreamCodec.of(
        (buf, d) -> {
            buf.writeVarInt(d.type.ordinal());
            if (d.type == Type.OVERRIDE) {
                ComponentSerialization.STREAM_CODEC.encode(buf, d.text.orElse(Component.empty()));
            }
        },
        buf -> {
            Type type = Type.values()[buf.readVarInt()];
            return switch (type) {
                case DEFAULT -> DEFAULT;
                case HIDDEN -> HIDDEN;
                case OVERRIDE -> new AttributeDisplay(Type.OVERRIDE, Optional.of(ComponentSerialization.STREAM_CODEC.decode(buf)));
            };
        });

    public enum Type implements StringRepresentable {
        DEFAULT("default"), HIDDEN("hidden"), OVERRIDE("override");

        public static final Codec<Type> CODEC = StringRepresentable.fromEnum(Type::values);
        private final String name;

        Type(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return this.name;
        }
    }
}
