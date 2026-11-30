package com.coolfreeze23.vbparity.sweep.env;

import com.coolfreeze23.vbparity.sweep.env.modifier.AttributeModifier;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.MapLike;
import com.mojang.serialization.RecordBuilder;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Stream;
import net.minecraft.Util;
import net.minecraft.resources.ResourceLocation;

/**
 * Native 26.2 {@code AttributeTrack}: a modifier (field {@code modifier}, optional, default override) and a keyframe
 * track of its argument. Native builds the codec with DFU's {@code MapCodec.dispatch}, which 1.21.1's DFU lacks; the
 * same map codec is written out here (absent key = override, override is not written).
 */
public record AttributeTrack<Value, Argument>(AttributeModifier<Value, Argument> modifier, KeyframeTrack<Argument> argumentTrack) {
   @SuppressWarnings({"unchecked", "rawtypes"})
   public static <Value> Codec<AttributeTrack<Value, ?>> createCodec(final EnvAttribute<Value> attribute) {
      Codec<AttributeModifier<Value, ?>> modifierCodec = attribute.type().modifierCodec();
      Function<AttributeModifier<Value, ?>, MapCodec<AttributeTrack<Value, ?>>> byModifier =
         Util.memoize(modifier -> (MapCodec) createCodecWithModifier(attribute, (AttributeModifier) modifier));
      return new MapCodec<AttributeTrack<Value, ?>>() {
         @Override
         public <T> Stream<T> keys(final DynamicOps<T> ops) {
            return Stream.of(ops.createString("modifier"), ops.createString("keyframes"), ops.createString("ease"));
         }

         @Override
         public <T> DataResult<AttributeTrack<Value, ?>> decode(final DynamicOps<T> ops, final MapLike<T> input) {
            T modifierInput = input.get("modifier");
            DataResult<AttributeModifier<Value, ?>> modifier = modifierInput == null
               ? DataResult.success(AttributeModifier.override())
               : modifierCodec.parse(ops, modifierInput);
            return modifier.flatMap(m -> byModifier.apply(m).decode(ops, input));
         }

         @Override
         public <T> RecordBuilder<T> encode(final AttributeTrack<Value, ?> input, final DynamicOps<T> ops, final RecordBuilder<T> prefix) {
            RecordBuilder<T> builder = byModifier.apply(input.modifier()).encode(input, ops, prefix);
            if (input.modifier() != (Object) AttributeModifier.override()) {
               builder.add("modifier", modifierCodec.encodeStart(ops, input.modifier()));
            }
            return builder;
         }
      }.codec();
   }

   private static <Value, Argument> MapCodec<AttributeTrack<Value, Argument>> createCodecWithModifier(
      final EnvAttribute<Value> attribute, final AttributeModifier<Value, Argument> modifier
   ) {
      return KeyframeTrack.mapCodec(modifier.argumentCodec(attribute)).xmap(track -> new AttributeTrack<>(modifier, track), AttributeTrack::argumentTrack);
   }

   public AttributeTrackSampler<Value, Argument> bakeSampler(
      final EnvAttribute<Value> attribute, final ResourceLocation clock, final Optional<Integer> periodTicks, final EnvClocks clockManager
   ) {
      return new AttributeTrackSampler<>(clock, periodTicks, this.modifier, this.argumentTrack, this.modifier.argumentKeyframeLerp(attribute), clockManager);
   }

   public static DataResult<AttributeTrack<?, ?>> validatePeriod(final AttributeTrack<?, ?> track, final int periodTicks) {
      return KeyframeTrack.validatePeriod(track.argumentTrack(), periodTicks).map(ignored -> track);
   }
}
