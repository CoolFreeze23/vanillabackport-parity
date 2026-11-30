package com.coolfreeze23.vbparity.rdata;

import com.google.common.collect.MapMaker;
import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Map;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.level.dimension.DimensionType;

/**
 * DATA-S04: native jigsaw {@code max_distance_from_center}: an int (horizontal = vertical, as 1.21.1) or
 * {@code {"horizontal": 1..128, "vertical": 1..4064 (default 4064)}}. The structure keeps the int horizontal value; the
 * object form's vertical value is kept next to it and applied to the vertical half of the jigsaw search box.
 */
public final class NativeJigsaw {
    private record MaxDistance(int horizontal, int vertical) {
    }

    private static final Codec<MaxDistance> FULL_CODEC = RecordCodecBuilder.create(i -> i.group(
        Codec.intRange(1, 128).fieldOf("horizontal").forGetter(MaxDistance::horizontal),
        ExtraCodecs.intRange(1, DimensionType.Y_SIZE).optionalFieldOf("vertical", DimensionType.Y_SIZE).forGetter(MaxDistance::vertical)
    ).apply(i, MaxDistance::new));

    /** Vertical value of the {@code max_distance_from_center} decoded last on this thread, taken by the structure's constructor. */
    public static final ThreadLocal<Integer> DECODED_VERTICAL = new ThreadLocal<>();
    /** Object-form vertical distance per structure. */
    public static final Map<Object, Integer> VERTICAL = new MapMaker().weakKeys().makeMap();
    /** The vertical distance of the jigsaw structure whose pieces are being assembled on this thread. */
    public static final ThreadLocal<Integer> ASSEMBLING_VERTICAL = new ThreadLocal<>();

    private NativeJigsaw() {
    }

    public static Codec<Integer> maxDistanceCodec(Codec<Integer> horizontal) {
        return Codec.either(FULL_CODEC, horizontal).xmap(
            either -> either.map(full -> {
                DECODED_VERTICAL.set(full.vertical() == full.horizontal() ? null : full.vertical());
                return full.horizontal();
            }, value -> {
                DECODED_VERTICAL.remove();
                return value;
            }),
            Either::right);
    }
}
