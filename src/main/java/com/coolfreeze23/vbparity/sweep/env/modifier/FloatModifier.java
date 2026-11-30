package com.coolfreeze23.vbparity.sweep.env.modifier;

import com.coolfreeze23.vbparity.sweep.env.EnvAttribute;
import com.coolfreeze23.vbparity.sweep.env.LerpFunction;
import com.coolfreeze23.vbparity.sweep.env.NArgb;

import com.mojang.serialization.Codec;
import net.minecraft.util.Mth;

public interface FloatModifier<Argument> extends AttributeModifier<Float, Argument> {
   FloatModifier<FloatWithAlpha> ALPHA_BLEND = new FloatModifier<FloatWithAlpha>() {
      public Float apply(final Float subject, final FloatWithAlpha argument) {
         return Mth.lerp(argument.alpha(), subject, argument.value());
      }

      @Override
      public Codec<FloatWithAlpha> argumentCodec(final EnvAttribute<Float> type) {
         return FloatWithAlpha.CODEC;
      }

      @Override
      public LerpFunction<FloatWithAlpha> argumentKeyframeLerp(final EnvAttribute<Float> type) {
         return (alpha, from, to) -> new FloatWithAlpha(Mth.lerp(alpha, from.value(), to.value()), Mth.lerp(alpha, from.alpha(), to.alpha()));
      }
   };
   FloatModifier<Float> ADD = (FloatModifier.Simple) Float::sum;
   FloatModifier<Float> SUBTRACT = (FloatModifier.Simple)(a, b) -> a - b;
   FloatModifier<Float> MULTIPLY = (FloatModifier.Simple)(a, b) -> a * b;
   FloatModifier<Float> MINIMUM = (FloatModifier.Simple) Math::min;
   FloatModifier<Float> MAXIMUM = (FloatModifier.Simple) Math::max;

   @FunctionalInterface
   public interface Simple extends FloatModifier<Float> {
      @Override
      default Codec<Float> argumentCodec(final EnvAttribute<Float> type) {
         return Codec.FLOAT;
      }

      @Override
      default LerpFunction<Float> argumentKeyframeLerp(final EnvAttribute<Float> type) {
         return LerpFunction.ofFloat();
      }
   }
}
