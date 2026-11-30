package com.coolfreeze23.vbparity.sweep.env;

import com.google.common.collect.Sets;
import java.util.Set;
import com.coolfreeze23.vbparity.sweep.env.modifier.ColorModifier;
import com.coolfreeze23.vbparity.sweep.env.modifier.FloatModifier;
import com.coolfreeze23.vbparity.sweep.env.modifier.FloatWithAlpha;
import net.minecraft.world.level.Level;

/** Native 26.2 {@code WeatherAttributes}: the built-in rain and thunder layers. */
public class WeatherAttributes {
   /** Native Timelines.NIGHT_SKY_LIGHT_COLOR. */
   public static final int NIGHT_SKY_LIGHT_COLOR = NArgb.colorFromFloat(1.0F, 0.48F, 0.48F, 1.0F);
   public static final EnvAttributeMap RAIN = EnvAttributeMap.builder()
      .modify(EnvAttributes.SKY_COLOR, ColorModifier.BLEND_TO_GRAY, new ColorModifier.BlendToGray(0.6F, 0.75F))
      .modify(EnvAttributes.FOG_COLOR, ColorModifier.MULTIPLY_RGB, NArgb.colorFromFloat(1.0F, 0.5F, 0.5F, 0.6F))
      .modify(EnvAttributes.CLOUD_COLOR, ColorModifier.BLEND_TO_GRAY, new ColorModifier.BlendToGray(0.24F, 0.5F))
      .modify(EnvAttributes.SKY_LIGHT_LEVEL, FloatModifier.ALPHA_BLEND, new FloatWithAlpha(4.0F, 0.3125F))
      .modify(EnvAttributes.SKY_LIGHT_COLOR, ColorModifier.ALPHA_BLEND, NArgb.color(0.3125F, NIGHT_SKY_LIGHT_COLOR))
      .modify(EnvAttributes.SKY_LIGHT_FACTOR, FloatModifier.ALPHA_BLEND, new FloatWithAlpha(0.24F, 0.3125F))
      .set(EnvAttributes.STAR_BRIGHTNESS, 0.0F)
      .modify(EnvAttributes.SUNRISE_SUNSET_COLOR, ColorModifier.MULTIPLY_ARGB, NArgb.colorFromFloat(1.0F, 0.5F, 0.5F, 0.6F))
      .set(EnvAttributes.BEES_STAY_IN_HIVE, true)
      .build();
   public static final EnvAttributeMap THUNDER = EnvAttributeMap.builder()
      .modify(EnvAttributes.SKY_COLOR, ColorModifier.BLEND_TO_GRAY, new ColorModifier.BlendToGray(0.24F, 0.94F))
      .modify(EnvAttributes.FOG_COLOR, ColorModifier.MULTIPLY_RGB, NArgb.colorFromFloat(1.0F, 0.25F, 0.25F, 0.3F))
      .modify(EnvAttributes.CLOUD_COLOR, ColorModifier.BLEND_TO_GRAY, new ColorModifier.BlendToGray(0.095F, 0.94F))
      .modify(EnvAttributes.SKY_LIGHT_LEVEL, FloatModifier.ALPHA_BLEND, new FloatWithAlpha(4.0F, 0.52734375F))
      .modify(EnvAttributes.SKY_LIGHT_COLOR, ColorModifier.ALPHA_BLEND, NArgb.color(0.52734375F, NIGHT_SKY_LIGHT_COLOR))
      .modify(EnvAttributes.SKY_LIGHT_FACTOR, FloatModifier.ALPHA_BLEND, new FloatWithAlpha(0.24F, 0.52734375F))
      .set(EnvAttributes.STAR_BRIGHTNESS, 0.0F)
      .modify(EnvAttributes.SUNRISE_SUNSET_COLOR, ColorModifier.MULTIPLY_ARGB, NArgb.colorFromFloat(1.0F, 0.25F, 0.25F, 0.3F))
      .set(EnvAttributes.BEES_STAY_IN_HIVE, true)
      .build();
   private static final Set<EnvAttribute<?>> WEATHER_ATTRIBUTES = Sets.union(RAIN.keySet(), THUNDER.keySet());

   public static void addBuiltinLayers(final EnvSystem.Builder system, final WeatherAttributes.WeatherAccess weatherAccess) {
      for (EnvAttribute<?> attribute : WEATHER_ATTRIBUTES) {
         addLayer(system, weatherAccess, attribute);
      }
   }

   private static <Value> void addLayer(
      final EnvSystem.Builder system, final WeatherAttributes.WeatherAccess weatherAccess, final EnvAttribute<Value> attribute
   ) {
      EnvAttributeMap.Entry<Value, ?> rainEntry = RAIN.get(attribute);
      EnvAttributeMap.Entry<Value, ?> thunderEntry = THUNDER.get(attribute);
      system.addTimeBasedLayer(attribute, (result, cacheTickId) -> {
         float thunderLevel = weatherAccess.thunderLevel();
         float rainLevel = weatherAccess.rainLevel() - thunderLevel;
         if (rainEntry != null && rainLevel > 0.0F) {
            Value rainValue = rainEntry.applyModifier(result);
            result = attribute.type().stateChangeLerp().apply(rainLevel, result, rainValue);
         }

         if (thunderEntry != null && thunderLevel > 0.0F) {
            Value thunderValue = thunderEntry.applyModifier(result);
            result = attribute.type().stateChangeLerp().apply(thunderLevel, result, thunderValue);
         }

         return result;
      });
   }

   public interface WeatherAccess {
      static WeatherAttributes.WeatherAccess from(final Level level) {
         return new WeatherAttributes.WeatherAccess() {
            @Override
            public float rainLevel() {
               return level.getRainLevel(1.0F);
            }

            @Override
            public float thunderLevel() {
               return level.getThunderLevel(1.0F);
            }
         };
      }

      float rainLevel();

      float thunderLevel();
   }
}
