package com.coolfreeze23.vbparity.rdata.mixin;

import com.coolfreeze23.vbparity.rdata.NativeLootFields;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.MapLike;
import net.minecraft.world.level.storage.loot.functions.SmeltItemFunction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** DATA-L01: native {@code furnace_smelt} field {@code use_input_count} (default true), read by {@link SmeltItemFunctionMixin}. */
@Mixin(SmeltItemFunction.class)
public abstract class SmeltItemFunctionCodecMixin {
    @ModifyExpressionValue(method = "<clinit>", at = @At(value = "INVOKE",
        target = "Lcom/mojang/serialization/codecs/RecordCodecBuilder;mapCodec(Ljava/util/function/Function;)Lcom/mojang/serialization/MapCodec;"))
    private static MapCodec<SmeltItemFunction> vbp$useInputCount(MapCodec<SmeltItemFunction> codec) {
        return NativeLootFields.wrap(codec, "use_input_count", new NativeLootFields.Decoder<>() {
            @Override
            public <T> DataResult<SmeltItemFunction> decode(DynamicOps<T> ops, MapLike<T> input, MapCodec<SmeltItemFunction> inner) {
                T flag = input.get("use_input_count");
                DataResult<SmeltItemFunction> result = inner.decode(ops, input);
                if (flag == null) {
                    return result;
                }
                return ops.getBooleanValue(flag).flatMap(use -> result.map(function -> {
                    if (!use) {
                        NativeLootFields.SMELT_ONE_INPUT.put(function, Boolean.TRUE);
                    }
                    return function;
                }));
            }
        }, "use_input_count");
    }
}
