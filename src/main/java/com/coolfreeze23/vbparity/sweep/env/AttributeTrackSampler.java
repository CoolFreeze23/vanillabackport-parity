package com.coolfreeze23.vbparity.sweep.env;

import java.util.Optional;
import net.minecraft.resources.ResourceLocation;
import com.coolfreeze23.vbparity.sweep.env.modifier.AttributeModifier;
import org.jetbrains.annotations.Nullable;

public class AttributeTrackSampler<Value, Argument> implements EnvLayer.TimeBased<Value> {
   private final ResourceLocation clock;
   private final AttributeModifier<Value, Argument> modifier;
   private final KeyframeTrackSampler<Argument> argumentSampler;
   private final EnvClocks clockManager;
   private int cachedTickId;
   @Nullable
   private Argument cachedArgument;

   public AttributeTrackSampler(
      final ResourceLocation clock,
      final Optional<Integer> periodTicks,
      final AttributeModifier<Value, Argument> modifier,
      final KeyframeTrack<Argument> argumentTrack,
      final LerpFunction<Argument> argumentLerp,
      final EnvClocks clockManager
   ) {
      this.clock = clock;
      this.modifier = modifier;
      this.clockManager = clockManager;
      this.argumentSampler = argumentTrack.bakeSampler(periodTicks, argumentLerp);
   }

   @Override
   public Value applyTimeBased(final Value baseValue, final int cacheTickId) {
      if (this.cachedArgument == null || cacheTickId != this.cachedTickId) {
         this.cachedTickId = cacheTickId;
         this.cachedArgument = this.argumentSampler.sample(this.clockManager.getTotalTicks(this.clock));
      }

      return this.modifier.apply(baseValue, this.cachedArgument);
   }
}
