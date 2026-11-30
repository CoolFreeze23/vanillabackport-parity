package com.coolfreeze23.vbparity.sweep.env;

import com.google.common.annotations.VisibleForTesting;
import it.unimi.dsi.fastutil.objects.Reference2ObjectOpenHashMap;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import com.coolfreeze23.vbparity.systems.time.TimeRegistries;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Native 26.2 {@code EnvironmentAttributeSystem} (layers: dimension constants, biome positional, timelines, weather). */
public class EnvSystem {
   private final Map<EnvAttribute<?>, EnvSystem.ValueSampler<?>> attributeSamplers = new Reference2ObjectOpenHashMap();

   private EnvSystem(final Map<EnvAttribute<?>, List<EnvLayer<?>>> layersByAttribute) {
      layersByAttribute.forEach(
         (attribute, layers) -> this.attributeSamplers
            .put(
               (EnvAttribute<?>)attribute,
               this.bakeLayerSampler((EnvAttribute<?>)attribute, (List<? extends EnvLayer<?>>)layers)
            )
      );
   }

   private <Value> EnvSystem.ValueSampler<Value> bakeLayerSampler(
      final EnvAttribute<Value> attribute, final List<? extends EnvLayer<?>> untypedLayers
   ) {
      List<EnvLayer<Value>> layers = new ArrayList<>((Collection<? extends EnvLayer<Value>>)untypedLayers);
      Value constantBaseValue = attribute.defaultValue();

      while (!layers.isEmpty()) {
         if (!(layers.getFirst() instanceof EnvLayer.Constant<Value> constantLayer)) {
            break;
         }

         constantBaseValue = constantLayer.applyConstant(constantBaseValue);
         layers.removeFirst();
      }

      boolean isAffectedByPosition = layers.stream().anyMatch(layer -> layer instanceof EnvLayer.Positional);
      return new EnvSystem.ValueSampler<>(attribute, constantBaseValue, List.copyOf(layers), isAffectedByPosition);
   }

   public static EnvSystem.Builder builder() {
      return new EnvSystem.Builder();
   }

   public void invalidateTickCache() {
      this.attributeSamplers.values().forEach(EnvSystem.ValueSampler::invalidateTickCache);
   }

   @Nullable
   private <Value> EnvSystem.ValueSampler<Value> getValueSampler(final EnvAttribute<Value> attribute) {
      return (EnvSystem.ValueSampler<Value>)this.attributeSamplers.get(attribute);
   }

   public <Value> Value getDimensionValue(final EnvAttribute<Value> attribute) {
      EnvSystem.ValueSampler<Value> sampler = this.getValueSampler(attribute);
      return sampler == null ? attribute.defaultValue() : sampler.getDimensionValue();
   }

   public <Value> Value getValue(final EnvAttribute<Value> attribute, final Vec3 pos, @Nullable final SpatialInterpolator biomeInterpolator) {
      EnvSystem.ValueSampler<Value> sampler = this.getValueSampler(attribute);
      return sampler == null ? attribute.defaultValue() : sampler.getValue(pos, biomeInterpolator);
   }

   /** Native EnvironmentAttributeReader.getValue(attribute, BlockPos): the block centre. */
   public <Value> Value getValue(final EnvAttribute<Value> attribute, final BlockPos pos) {
      return this.getValue(attribute, Vec3.atCenterOf(pos), null);
   }

   public <Value> Value getValue(final EnvAttribute<Value> attribute, final Vec3 pos) {
      return this.getValue(attribute, pos, null);
   }

   @VisibleForTesting
   <Value> Value getConstantBaseValue(final EnvAttribute<Value> attribute) {
      EnvSystem.ValueSampler<Value> sampler = this.getValueSampler(attribute);
      return sampler != null ? sampler.baseValue : attribute.defaultValue();
   }

   @VisibleForTesting
   boolean isAffectedByPosition(final EnvAttribute<?> attribute) {
      EnvSystem.ValueSampler<?> sampler = this.getValueSampler(attribute);
      return sampler != null && sampler.isAffectedByPosition;
   }

   public static class Builder {
      private final Map<EnvAttribute<?>, List<EnvLayer<?>>> layersByAttribute = new HashMap<>();

      private Builder() {
      }

      public EnvSystem.Builder addConstantLayer(final EnvAttributeMap attributeMap) {
         for (EnvAttribute<?> attribute : attributeMap.keySet()) {
            this.addConstantEntry(attribute, attributeMap);
         }

         return this;
      }

      private <Value> EnvSystem.Builder addConstantEntry(
         final EnvAttribute<Value> attribute, final EnvAttributeMap attributeMap
      ) {
         EnvAttributeMap.Entry<Value, ?> entry = attributeMap.get(attribute);
         if (entry == null) {
            throw new IllegalArgumentException("Missing attribute " + attribute);
         } else {
            return this.addConstantLayer(attribute, entry::applyModifier);
         }
      }

      public <Value> EnvSystem.Builder addConstantLayer(
         final EnvAttribute<Value> attribute, final EnvLayer.Constant<Value> layer
      ) {
         return this.addLayer(attribute, layer);
      }

      public <Value> EnvSystem.Builder addTimeBasedLayer(
         final EnvAttribute<Value> attribute, final EnvLayer.TimeBased<Value> layer
      ) {
         return this.addLayer(attribute, layer);
      }

      public <Value> EnvSystem.Builder addPositionalLayer(
         final EnvAttribute<Value> attribute, final EnvLayer.Positional<Value> layer
      ) {
         return this.addLayer(attribute, layer);
      }

      private <Value> EnvSystem.Builder addLayer(final EnvAttribute<Value> attribute, final EnvLayer<Value> layer) {
         this.layersByAttribute.computeIfAbsent(attribute, t -> new ArrayList<>()).add(layer);
         return this;
      }

      public EnvSystem.Builder addTimelineLayer(final TimeRegistries.TimelineDef timeline, final ResourceLocation clockId, final EnvClocks clocks) {
         for (EnvAttribute<?> attribute : timeline.tracks().keySet()) {
            this.addTimelineLayerForAttribute(timeline, attribute, clockId, clocks);
         }

         return this;
      }

      private <Value> void addTimelineLayerForAttribute(
         final TimeRegistries.TimelineDef timeline, final EnvAttribute<Value> attribute, final ResourceLocation clockId, final EnvClocks clocks
      ) {
         this.addTimeBasedLayer(attribute, timeline.createTrackSampler(attribute, clockId, clocks));
      }

      public EnvSystem build() {
         return new EnvSystem(this.layersByAttribute);
      }
   }

   private static class ValueSampler<Value> {
      private final EnvAttribute<Value> attribute;
      private final Value baseValue;
      private final List<EnvLayer<Value>> layers;
      private final boolean isAffectedByPosition;
      @Nullable
      private Value cachedTickValue;
      private int cacheTickId;

      private ValueSampler(
         final EnvAttribute<Value> attribute,
         final Value baseValue,
         final List<EnvLayer<Value>> layers,
         final boolean isAffectedByPosition
      ) {
         this.attribute = attribute;
         this.baseValue = baseValue;
         this.layers = layers;
         this.isAffectedByPosition = isAffectedByPosition;
      }

      public void invalidateTickCache() {
         this.cachedTickValue = null;
         this.cacheTickId++;
      }

      public Value getDimensionValue() {
         if (this.cachedTickValue != null) {
            return this.cachedTickValue;
         } else {
            Value result = this.computeValueNotPositional();
            this.cachedTickValue = result;
            return result;
         }
      }

      public Value getValue(final Vec3 pos, @Nullable final SpatialInterpolator biomeInterpolator) {
         return !this.isAffectedByPosition ? this.getDimensionValue() : this.computeValuePositional(pos, biomeInterpolator);
      }

      private Value computeValuePositional(final Vec3 pos, @Nullable final SpatialInterpolator biomeInterpolator) {
         Value result = this.baseValue;

         for (EnvLayer<Value> layer : this.layers) {
            result = (Value)(switch (layer) {
               case EnvLayer.Constant<Value> constantLayer -> constantLayer.applyConstant(result);
               case EnvLayer.TimeBased<Value> timeBasedLayer -> timeBasedLayer.applyTimeBased(result, this.cacheTickId);
               case EnvLayer.Positional<Value> positionalLayer -> positionalLayer.applyPositional(
                  result, Objects.requireNonNull(pos), biomeInterpolator
               );
               default -> throw new MatchException(null, null);
            });
         }

         return this.attribute.sanitizeValue(result);
      }

      private Value computeValueNotPositional() {
         Value result = this.baseValue;

         for (EnvLayer<Value> layer : this.layers) {
            result = (Value)(switch (layer) {
               case EnvLayer.Constant<Value> constantLayer -> constantLayer.applyConstant(result);
               case EnvLayer.TimeBased<Value> timeBasedLayer -> timeBasedLayer.applyTimeBased(result, this.cacheTickId);
               case EnvLayer.Positional<Value> ignored -> result;
               default -> throw new MatchException(null, null);
            });
         }

         return this.attribute.sanitizeValue(result);
      }
   }
}
