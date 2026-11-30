package com.coolfreeze23.vbparity.sweep.env;

import it.unimi.dsi.fastutil.objects.ObjectIterator;
import it.unimi.dsi.fastutil.objects.Reference2DoubleArrayMap;
import it.unimi.dsi.fastutil.objects.Reference2DoubleMaps;
import it.unimi.dsi.fastutil.objects.Reference2DoubleMap.Entry;
import java.util.Objects;

public class SpatialInterpolator {
   private final Reference2DoubleArrayMap<EnvAttributeMap> weightsBySource = new Reference2DoubleArrayMap();

   public void clear() {
      this.weightsBySource.clear();
   }

   public SpatialInterpolator accumulate(final double weight, final EnvAttributeMap attributes) {
      this.weightsBySource.mergeDouble(attributes, weight, Double::sum);
      return this;
   }

   public <Value> Value applyAttributeLayer(final EnvAttribute<Value> attribute, final Value baseValue) {
      if (this.weightsBySource.isEmpty()) {
         return baseValue;
      } else if (this.weightsBySource.size() == 1) {
         EnvAttributeMap sourceAttributes = (EnvAttributeMap)this.weightsBySource.keySet().iterator().next();
         return sourceAttributes.applyModifier(attribute, baseValue);
      } else {
         LerpFunction<Value> lerp = attribute.type().spatialLerp();
         Value resultValue = null;
         double accumulatedWeight = 0.0;
         ObjectIterator var7 = Reference2DoubleMaps.fastIterable(this.weightsBySource).iterator();

         while (var7.hasNext()) {
            Entry<EnvAttributeMap> entry = (Entry<EnvAttributeMap>)var7.next();
            EnvAttributeMap sourceAttributes = (EnvAttributeMap)entry.getKey();
            double sourceWeight = entry.getDoubleValue();
            Value sourceValue = sourceAttributes.applyModifier(attribute, baseValue);
            accumulatedWeight += sourceWeight;
            if (resultValue == null) {
               resultValue = sourceValue;
            } else {
               float relativeFraction = (float)(sourceWeight / accumulatedWeight);
               resultValue = lerp.apply(relativeFraction, resultValue, sourceValue);
            }
         }

         return Objects.requireNonNull(resultValue);
      }
   }
}
