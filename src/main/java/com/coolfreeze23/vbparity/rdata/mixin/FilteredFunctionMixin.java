package com.coolfreeze23.vbparity.rdata.mixin;

import com.coolfreeze23.vbparity.rdata.NativeLootFields;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.MapLike;
import java.util.Map;
import net.minecraft.advancements.critereon.ItemPredicate;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.FilteredFunction;
import net.minecraft.world.level.storage.loot.functions.LootItemFunction;
import net.minecraft.world.level.storage.loot.functions.LootItemFunctions;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * DATA-L01: native {@code filtered} has optional {@code on_pass} and {@code on_fail} instead of the required
 * {@code modifier}. A native entry decodes with {@code modifier = on_pass} (an empty {@code sequence}, the identity,
 * when absent); {@code on_fail} is kept next to the function and applied when the filter fails, as native {@code run}.
 * 1.21.1 data ({@code modifier}) decodes unchanged.
 */
@Mixin(FilteredFunction.class)
public abstract class FilteredFunctionMixin {
    @Shadow
    @Final
    private ItemPredicate filter;

    @ModifyExpressionValue(method = "<clinit>", at = @At(value = "INVOKE",
        target = "Lcom/mojang/serialization/codecs/RecordCodecBuilder;mapCodec(Ljava/util/function/Function;)Lcom/mojang/serialization/MapCodec;"))
    private static MapCodec<FilteredFunction> vbp$nativeFields(MapCodec<FilteredFunction> codec) {
        return NativeLootFields.wrap(codec, "on_pass/on_fail", new NativeLootFields.Decoder<>() {
            @Override
            public <T> DataResult<FilteredFunction> decode(DynamicOps<T> ops, MapLike<T> input, MapCodec<FilteredFunction> inner) {
                T pass = input.get("on_pass");
                T fail = input.get("on_fail");
                if (input.get("modifier") != null || pass == null && fail == null) {
                    return inner.decode(ops, input);
                }
                T modifier = pass != null ? pass : ops.createMap(Map.of(
                    ops.createString("function"), ops.createString("minecraft:sequence"),
                    ops.createString("functions"), ops.emptyList()));
                MapLike<T> rewritten = NativeLootFields.with(ops, input, "modifier", modifier);
                DataResult<FilteredFunction> result = inner.decode(ops, rewritten);
                if (fail == null) {
                    return result;
                }
                return result.flatMap(function -> LootItemFunctions.ROOT_CODEC.parse(ops, fail).map(onFail -> {
                    NativeLootFields.FILTER_ON_FAIL.put(function, onFail);
                    return function;
                }));
            }
        }, "on_pass", "on_fail");
    }

    @Inject(method = "run", at = @At("HEAD"), cancellable = true)
    private void vbp$onFail(ItemStack stack, LootContext context, CallbackInfoReturnable<ItemStack> cir) {
        LootItemFunction onFail = NativeLootFields.FILTER_ON_FAIL.get(this);
        if (onFail != null && !this.filter.test(stack)) {
            cir.setReturnValue(onFail.apply(stack, context));
        }
    }
}
