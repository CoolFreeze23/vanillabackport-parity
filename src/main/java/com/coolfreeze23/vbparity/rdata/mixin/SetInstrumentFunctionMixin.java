package com.coolfreeze23.vbparity.rdata.mixin;

import com.coolfreeze23.vbparity.rdata.NativeLootFields;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.MapLike;
import java.util.Optional;
import net.minecraft.core.HolderSet;
import net.minecraft.core.RegistryCodecs;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.Instrument;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.SetInstrumentFunction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * DATA-L01: native {@code set_instrument} {@code options} is a holder set (a tag, one id or a list). A tag string still
 * decodes as 1.21.1; an id or a list is decoded as the native holder set and used by {@code run} with native
 * {@code options.getRandomElement(random)} (the same single {@code nextInt(size)} draw as the 1.21.1 tag path).
 */
@Mixin(SetInstrumentFunction.class)
public abstract class SetInstrumentFunctionMixin {
    @ModifyExpressionValue(method = "<clinit>", at = @At(value = "INVOKE",
        target = "Lcom/mojang/serialization/codecs/RecordCodecBuilder;mapCodec(Ljava/util/function/Function;)Lcom/mojang/serialization/MapCodec;"))
    private static MapCodec<SetInstrumentFunction> vbp$holderSet(MapCodec<SetInstrumentFunction> codec) {
        return NativeLootFields.wrap(codec, "options holder set", new NativeLootFields.Decoder<>() {
            @Override
            public <T> DataResult<SetInstrumentFunction> decode(DynamicOps<T> ops, MapLike<T> input, MapCodec<SetInstrumentFunction> inner) {
                T options = input.get("options");
                Optional<String> asString = options == null ? Optional.empty() : ops.getStringValue(options).result();
                if (options == null || asString.isPresent() && asString.get().startsWith("#")) {
                    return inner.decode(ops, input);
                }
                return RegistryCodecs.homogeneousList(Registries.INSTRUMENT).parse(ops, options).flatMap(set -> inner
                    .decode(ops, NativeLootFields.with(ops, input, "options", ops.createString("#minecraft:goat_horns")))
                    .map(function -> {
                        NativeLootFields.INSTRUMENT_OPTIONS.put(function, set);
                        return function;
                    }));
            }
        });
    }

    @Inject(method = "run", at = @At("HEAD"), cancellable = true)
    private void vbp$nativeOptions(ItemStack stack, LootContext context, CallbackInfoReturnable<ItemStack> cir) {
        HolderSet<Instrument> options = NativeLootFields.INSTRUMENT_OPTIONS.get(this);
        if (options != null) {
            options.getRandomElement(context.getRandom()).ifPresent(holder -> stack.set(DataComponents.INSTRUMENT, holder));
            cir.setReturnValue(stack);
        }
    }
}
