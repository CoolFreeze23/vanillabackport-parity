package com.coolfreeze23.vbparity.rdata.mixin;

import com.coolfreeze23.vbparity.rdata.NativeLootFields;
import com.coolfreeze23.vbparity.systems.component.type.VariantComponents;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.MapLike;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.CopyComponentsFunction;
import net.minecraft.world.level.storage.loot.parameters.LootContextParam;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * DATA-L01: native {@code copy_components} sources: every entity target and {@code tool}, besides {@code block_entity}.
 * As native {@code run}: a tool's component map is applied through the include/exclude filter; an entity is read type by
 * type (the include list, else every component type) through its native components (custom name and the variant
 * components of {@link VariantComponents}).
 */
@Mixin(CopyComponentsFunction.class)
public abstract class CopyComponentsFunctionMixin {
    @Shadow
    @Final
    private Optional<List<DataComponentType<?>>> include;
    @Shadow
    @Final
    private Optional<List<DataComponentType<?>>> exclude;
    @Shadow
    @Final
    private Predicate<DataComponentType<?>> bakedPredicate;

    @ModifyExpressionValue(method = "<clinit>", at = @At(value = "INVOKE",
        target = "Lcom/mojang/serialization/codecs/RecordCodecBuilder;mapCodec(Ljava/util/function/Function;)Lcom/mojang/serialization/MapCodec;"))
    private static MapCodec<CopyComponentsFunction> vbp$nativeSources(MapCodec<CopyComponentsFunction> codec) {
        return NativeLootFields.wrap(codec, "native sources", new NativeLootFields.Decoder<>() {
            @Override
            public <T> DataResult<CopyComponentsFunction> decode(DynamicOps<T> ops, MapLike<T> input, MapCodec<CopyComponentsFunction> inner) {
                Optional<String> source = NativeLootFields.string(ops, input, "source");
                if (source.isEmpty() || "block_entity".equals(source.get())) {
                    return inner.decode(ops, input);
                }
                Optional<LootContextParam<?>> param = NativeLootFields.nativeSource(source.get());
                if (param.isEmpty()) {
                    return DataResult.error(() -> "Unknown copy_components source " + source.get());
                }
                return inner.decode(ops, NativeLootFields.with(ops, input, "source", ops.createString("block_entity"))).map(function -> {
                    NativeLootFields.SOURCE_PARAM.put(function, param.get());
                    return function;
                });
            }
        });
    }

    @Inject(method = "run", at = @At("HEAD"), cancellable = true)
    private void vbp$nativeSource(ItemStack stack, LootContext context, CallbackInfoReturnable<ItemStack> cir) {
        LootContextParam<?> param = NativeLootFields.SOURCE_PARAM.get(this);
        if (param == null) {
            return;
        }
        Object source = context.getParamOrNull(param);
        if (source instanceof ItemStack tool) {
            stack.applyComponents(tool.getComponents().filter(this.bakedPredicate));
        } else if (source instanceof Entity entity) {
            Collection<DataComponentType<?>> excluded = this.exclude.orElse(List.of());
            Collection<DataComponentType<?>> types = this.include.isPresent()
                ? this.include.get() : BuiltInRegistries.DATA_COMPONENT_TYPE.stream().toList();
            for (DataComponentType<?> type : types) {
                if (!excluded.contains(type)) {
                    vbp$copy(stack, entity, type);
                }
            }
        }
        cir.setReturnValue(stack);
    }

    @Unique
    private static <V> void vbp$copy(ItemStack stack, Entity entity, DataComponentType<V> type) {
        V value = type == (Object) DataComponents.CUSTOM_NAME ? (V) entity.getCustomName() : VariantComponents.get(entity, type);
        if (value != null) {
            stack.set(type, value);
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
