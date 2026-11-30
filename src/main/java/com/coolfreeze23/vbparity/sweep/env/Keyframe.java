package com.coolfreeze23.vbparity.sweep.env;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

public record Keyframe<T>(int ticks, T value) {
   public static <T> Codec<Keyframe<T>> codec(final Codec<T> valueCodec) {
      return RecordCodecBuilder.create(
         i -> i.group(net.minecraft.util.ExtraCodecs.NON_NEGATIVE_INT.fieldOf("ticks").forGetter(Keyframe::ticks), valueCodec.fieldOf("value").forGetter(Keyframe::value))
            .apply(i, Keyframe::new)
      );
   }
}
