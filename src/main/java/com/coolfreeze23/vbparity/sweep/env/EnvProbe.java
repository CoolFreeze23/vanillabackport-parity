package com.coolfreeze23.vbparity.sweep.env;

import it.unimi.dsi.fastutil.objects.Reference2ObjectOpenHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Native 26.2 {@code EnvironmentAttributeProbe}: the camera's per-tick attribute values, lerped by partial tick. */
public class EnvProbe {
   private final Map<EnvAttribute<?>, EnvProbe.ValueProbe<?>> valueProbes = new Reference2ObjectOpenHashMap();
   private final Function<EnvAttribute<?>, EnvProbe.ValueProbe<?>> valueProbeFactory = x$0 -> new EnvProbe.ValueProbe<>(
      x$0
   );
   @Nullable
   private Level level;
   @Nullable
   private Vec3 position;
   private final SpatialInterpolator biomeInterpolator = new SpatialInterpolator();

   public void reset() {
      this.level = null;
      this.position = null;
      this.biomeInterpolator.clear();
      this.valueProbes.clear();
   }

   public void tick(final Level level, final Vec3 position) {
      this.level = level;
      this.position = position;
      this.valueProbes.values().removeIf(EnvProbe.ValueProbe::tick);
      this.biomeInterpolator.clear();
      GaussianSampler.sample(
         position.scale(0.25),
         level.getBiomeManager()::getNoiseBiomeAtQuart,
         (weight, biome) -> this.biomeInterpolator.accumulate(weight, this.biomeAttributes(biome))
      );
   }

   private EnvAttributeMap biomeAttributes(final net.minecraft.core.Holder<net.minecraft.world.level.biome.Biome> biome) {
      EnvData data = this.level == null ? null : EnvRuntime.data(this.level);
      return data == null ? EnvAttributeMap.EMPTY : EnvRuntime.biomeAttributes(data, biome);
   }

   public <Value> Value getValue(final EnvAttribute<Value> attribute, final float partialTicks) {
      EnvProbe.ValueProbe<Value> valueProbe = (EnvProbe.ValueProbe<Value>)this.valueProbes
         .computeIfAbsent(attribute, this.valueProbeFactory);
      return valueProbe.get(attribute, partialTicks);
   }

   private class ValueProbe<Value> {
      private Value lastValue;
      @Nullable
      private Value newValue;

      public ValueProbe(final EnvAttribute<Value> attribute) {
         Value value = this.getValueFromLevel(attribute);
         this.lastValue = value;
         this.newValue = value;
      }

      private Value getValueFromLevel(final EnvAttribute<Value> attribute) {
         EnvSystem system = EnvProbe.this.level == null ? null : EnvRuntime.system(EnvProbe.this.level);
         return system != null && EnvProbe.this.position != null
            ? system.getValue(attribute, EnvProbe.this.position, EnvProbe.this.biomeInterpolator)
            : attribute.defaultValue();
      }

      public boolean tick() {
         if (this.newValue == null) {
            return true;
         } else {
            this.lastValue = this.newValue;
            this.newValue = null;
            return false;
         }
      }

      public Value get(final EnvAttribute<Value> attribute, final float partialTicks) {
         if (this.newValue == null) {
            this.newValue = this.getValueFromLevel(attribute);
         }

         return attribute.type().partialTickLerp().apply(partialTicks, this.lastValue, this.newValue);
      }
   }
}
