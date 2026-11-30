package com.coolfreeze23.vbparity.sweep.env.modifier;

import com.coolfreeze23.vbparity.sweep.env.EnvAttribute;
import com.coolfreeze23.vbparity.sweep.env.LerpFunction;
import com.coolfreeze23.vbparity.sweep.env.NArgb;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.Mth;

public interface ColorModifier<Argument> extends AttributeModifier<Integer, Argument> {
   ColorModifier<Integer> ALPHA_BLEND = new ColorModifier<Integer>() {
      public Integer apply(final Integer subject, final Integer argument) {
         return NArgb.alphaBlend(subject, argument);
      }

      @Override
      public Codec<Integer> argumentCodec(final EnvAttribute<Integer> type) {
         return NArgb.STRING_ARGB_COLOR;
      }

      @Override
      public LerpFunction<Integer> argumentKeyframeLerp(final EnvAttribute<Integer> type) {
         return LerpFunction.ofColor();
      }
   };
   ColorModifier<Integer> ADD = (ColorModifier.RgbModifier) NArgb::addRgb;
   ColorModifier<Integer> SUBTRACT = (ColorModifier.RgbModifier) NArgb::subtractRgb;
   ColorModifier<Integer> MULTIPLY_RGB = (ColorModifier.RgbModifier) NArgb::multiply;
   ColorModifier<Integer> MULTIPLY_ARGB = (ColorModifier.ArgbModifier) NArgb::multiply;
   ColorModifier<ColorModifier.BlendToGray> BLEND_TO_GRAY = new ColorModifier<ColorModifier.BlendToGray>() {
      public Integer apply(final Integer subject, final ColorModifier.BlendToGray argument) {
         int multipliedGreyscale = NArgb.scaleRGB(NArgb.greyscale(subject), argument.brightness);
         return NArgb.srgbLerp(argument.factor, subject, multipliedGreyscale);
      }

      @Override
      public Codec<ColorModifier.BlendToGray> argumentCodec(final EnvAttribute<Integer> type) {
         return ColorModifier.BlendToGray.CODEC;
      }

      @Override
      public LerpFunction<ColorModifier.BlendToGray> argumentKeyframeLerp(final EnvAttribute<Integer> type) {
         return (alpha, from, to) -> new ColorModifier.BlendToGray(Mth.lerp(alpha, from.brightness, to.brightness), Mth.lerp(alpha, from.factor, to.factor));
      }
   };

   @FunctionalInterface
   public interface ArgbModifier extends ColorModifier<Integer> {
      @Override
      default Codec<Integer> argumentCodec(final EnvAttribute<Integer> type) {
         return Codec.either(NArgb.STRING_ARGB_COLOR, NArgb.RGB_COLOR_CODEC)
            .xmap(Either::unwrap, color -> NArgb.alpha(color) == 255 ? Either.right(color) : Either.left(color));
      }

      @Override
      default LerpFunction<Integer> argumentKeyframeLerp(final EnvAttribute<Integer> type) {
         return LerpFunction.ofColor();
      }
   }

   public record BlendToGray(float brightness, float factor) {
      public static final Codec<ColorModifier.BlendToGray> CODEC = RecordCodecBuilder.create(
         i -> i.group(
               Codec.floatRange(0.0F, 1.0F).fieldOf("brightness").forGetter(ColorModifier.BlendToGray::brightness),
               Codec.floatRange(0.0F, 1.0F).fieldOf("factor").forGetter(ColorModifier.BlendToGray::factor)
            )
            .apply(i, ColorModifier.BlendToGray::new)
      );
   }

   @FunctionalInterface
   public interface RgbModifier extends ColorModifier<Integer> {
      @Override
      default Codec<Integer> argumentCodec(final EnvAttribute<Integer> type) {
         return NArgb.STRING_RGB_COLOR;
      }

      @Override
      default LerpFunction<Integer> argumentKeyframeLerp(final EnvAttribute<Integer> type) {
         return LerpFunction.ofColor();
      }
   }
}
