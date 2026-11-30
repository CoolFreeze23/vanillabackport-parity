package com.coolfreeze23.vbparity.rdata.mixin;

import com.coolfreeze23.vbparity.rdata.NativePredicateExtras;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.serialization.Codec;
import java.util.Map;
import net.minecraft.advancements.critereon.ItemPredicate;
import net.minecraft.advancements.critereon.ItemSubPredicate;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/**
 * DATA-A07 (6): an item predicate's {@code predicates} may name a data component instead of a sub-predicate type
 * (native {@code AnyValue}: the stack has that component). 1.21.1 refused the key, so the whole predicate failed to load.
 */
@Mixin(ItemPredicate.class)
public abstract class ItemPredicateAnyValueMixin {
    @Shadow
    @Final
    private Map<ItemSubPredicate.Type<?>, ItemSubPredicate> subPredicates;

    @ModifyExpressionValue(method = "lambda$static$0", at = @At(value = "FIELD",
        target = "Lnet/minecraft/advancements/critereon/ItemSubPredicate;CODEC:Lcom/mojang/serialization/Codec;"))
    private static Codec<Map<ItemSubPredicate.Type<?>, ItemSubPredicate>> vbp$anyValueKeys(Codec<Map<ItemSubPredicate.Type<?>, ItemSubPredicate>> codec) {
        return NativePredicateExtras.subPredicates(codec);
    }

    @ModifyReturnValue(method = "test(Lnet/minecraft/world/item/ItemStack;)Z", at = @At("RETURN"))
    private boolean vbp$anyValue(boolean matched, @Local(argsOnly = true) ItemStack stack) {
        return matched && NativePredicateExtras.anyValueMatches(this.subPredicates, stack::has);
    }
}
