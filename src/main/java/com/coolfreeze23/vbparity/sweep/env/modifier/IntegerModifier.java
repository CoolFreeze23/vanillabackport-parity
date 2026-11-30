package com.coolfreeze23.vbparity.sweep.env.modifier;

import com.coolfreeze23.vbparity.sweep.env.EnvAttribute;
import com.coolfreeze23.vbparity.sweep.env.LerpFunction;
import com.coolfreeze23.vbparity.sweep.env.NArgb;

import com.mojang.serialization.Codec;

public interface IntegerModifier<Argument> extends AttributeModifier<Integer, Argument> {
   IntegerModifier<Integer> ADD = (IntegerModifier.Simple) Integer::sum;
   IntegerModifier<Integer> SUBTRACT = (IntegerModifier.Simple) (a, b) -> a - b;
   IntegerModifier<Integer> MULTIPLY = (IntegerModifier.Simple) (a, b) -> a * b;
   IntegerModifier<Integer> MINIMUM = (IntegerModifier.Simple) Math::min;
   IntegerModifier<Integer> MAXIMUM = (IntegerModifier.Simple) Math::max;

   Integer apply(Integer integer, Argument argument);

   @FunctionalInterface
   public interface Simple extends IntegerModifier<Integer> {
      @Override
      default Codec<Integer> argumentCodec(final EnvAttribute<Integer> type) {
         return Codec.INT;
      }

      @Override
      default LerpFunction<Integer> argumentKeyframeLerp(final EnvAttribute<Integer> type) {
         return LerpFunction.ofInteger();
      }
   }
}
