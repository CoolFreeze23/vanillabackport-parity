package com.coolfreeze23.vbparity.sweep.env.modifier;

import com.coolfreeze23.vbparity.sweep.env.EnvAttribute;
import com.coolfreeze23.vbparity.sweep.env.LerpFunction;
import com.coolfreeze23.vbparity.sweep.env.NArgb;

import com.mojang.serialization.Codec;

public enum BooleanModifier implements AttributeModifier<Boolean, Boolean> {
   AND,
   NAND,
   OR,
   NOR,
   XOR,
   XNOR;

   public Boolean apply(final Boolean subject, final Boolean argument) {
      return switch (this) {
         case AND -> argument && subject;
         case NAND -> !argument || !subject;
         case OR -> argument || subject;
         case NOR -> !argument && !subject;
         case XOR -> argument ^ subject;
         case XNOR -> argument == subject;
      };
   }

   @Override
   public Codec<Boolean> argumentCodec(final EnvAttribute<Boolean> type) {
      return Codec.BOOL;
   }

   @Override
   public LerpFunction<Boolean> argumentKeyframeLerp(final EnvAttribute<Boolean> type) {
      return LerpFunction.ofConstant();
   }
}
