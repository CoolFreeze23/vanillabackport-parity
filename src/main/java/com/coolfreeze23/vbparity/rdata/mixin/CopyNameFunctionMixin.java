package com.coolfreeze23.vbparity.rdata.mixin;

import com.coolfreeze23.vbparity.rdata.NativeLootFields;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.MapLike;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.Nameable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.CopyNameFunction;
import net.minecraft.world.level.storage.loot.parameters.LootContextParam;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * DATA-L01: native {@code copy_name} sources ({@code attacker}, {@code direct_attacker}, {@code attacking_player},
 * {@code target_entity}, {@code interacting_entity}). The 1.21.1 names decode as before; a native name is decoded to
 * the parameter it reads and {@code run} copies that entity's custom name, as the 1.21.1 function does.
 */
@Mixin(CopyNameFunction.class)
public abstract class CopyNameFunctionMixin {
    @ModifyExpressionValue(method = "<clinit>", at = @At(value = "INVOKE",
        target = "Lcom/mojang/serialization/codecs/RecordCodecBuilder;mapCodec(Ljava/util/function/Function;)Lcom/mojang/serialization/MapCodec;"))
    private static MapCodec<CopyNameFunction> vbp$nativeSources(MapCodec<CopyNameFunction> codec) {
        return NativeLootFields.wrap(codec, "native sources", new NativeLootFields.Decoder<>() {
            @Override
            public <T> DataResult<CopyNameFunction> decode(DynamicOps<T> ops, MapLike<T> input, MapCodec<CopyNameFunction> inner) {
                Optional<String> source = NativeLootFields.string(ops, input, "source");
                if (source.isEmpty() || Set.of("this", "attacking_entity", "last_damage_player", "block_entity").contains(source.get())) {
                    return inner.decode(ops, input);
                }
                Optional<LootContextParam<?>> param = NativeLootFields.nativeSource(source.get());
                if (param.isEmpty() || "tool".equals(source.get())) {
                    return DataResult.error(() -> "Unknown copy_name source " + source.get());
                }
                return inner.decode(ops, NativeLootFields.with(ops, input, "source", ops.createString("this"))).map(function -> {
                    NativeLootFields.SOURCE_PARAM.put(function, param.get());
                    return function;
                });
            }
        });
    }

    @Inject(method = "run", at = @At("HEAD"), cancellable = true)
    private void vbp$nativeSource(ItemStack stack, LootContext context, CallbackInfoReturnable<ItemStack> cir) {
        LootContextParam<?> param = NativeLootFields.SOURCE_PARAM.get(this);
        if (param != null) {
            if (context.getParamOrNull(param) instanceof Nameable nameable) {
                stack.set(DataComponents.CUSTOM_NAME, nameable.getCustomName());
            }
            cir.setReturnValue(stack);
        }
    }

    @Inject(method = "getReferencedContextParams", at = @At("HEAD"), cancellable = true)
    private void vbp$nativeParams(CallbackInfoReturnable<Set<LootContextParam<?>>> cir) {
        LootContextParam<?> param = NativeLootFields.SOURCE_PARAM.get(this);
        if (param != null) {
            cir.setReturnValue(Set.of(param));
        }
    }
}
