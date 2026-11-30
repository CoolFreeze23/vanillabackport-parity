package com.coolfreeze23.vbparity.sweep.env;

import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public sealed interface EnvLayer<Value>
   permits EnvLayer.Constant,
   EnvLayer.Positional,
   EnvLayer.TimeBased {
   @FunctionalInterface
   public non-sealed interface Constant<Value> extends EnvLayer<Value> {
      Value applyConstant(Value baseValue);
   }

   @FunctionalInterface
   public non-sealed interface Positional<Value> extends EnvLayer<Value> {
      Value applyPositional(Value baseValue, Vec3 pos, @Nullable SpatialInterpolator biomeInterpolator);
   }

   @FunctionalInterface
   public non-sealed interface TimeBased<Value> extends EnvLayer<Value> {
      Value applyTimeBased(Value baseValue, int cacheTickId);
   }
}
