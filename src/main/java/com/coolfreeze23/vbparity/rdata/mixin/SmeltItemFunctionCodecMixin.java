package com.coolfreeze23.vbparity.rdata.mixin;

import com.coolfreeze23.vbparity.rdata.SmeltInputCountDecoder;
import com.coolfreeze23.vbparity.rdata.NativeLootFields;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.storage.loot.functions.SmeltItemFunction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** DATA-L01: native {@code furnace_smelt} field {@code use_input_count} (default true), read by {@link SmeltItemFunctionMixin}. */
@Mixin(SmeltItemFunction.class)
public abstract class SmeltItemFunctionCodecMixin {
    @ModifyExpressionValue(method = "<clinit>", at = @At(value = "INVOKE",
        target = "Lcom/mojang/serialization/codecs/RecordCodecBuilder;mapCodec(Ljava/util/function/Function;)Lcom/mojang/serialization/MapCodec;"))
    private static MapCodec<SmeltItemFunction> vbp$useInputCount(MapCodec<SmeltItemFunction> codec) {
        return NativeLootFields.wrap(codec, "use_input_count", new SmeltInputCountDecoder(), "use_input_count");
    }
}
