package com.coolfreeze23.vbparity.animals.tame.mixin;

import com.coolfreeze23.vbparity.animals.tame.CollarTags;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.entity.animal.Panda;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** PAS-TN-14: what pandas pick up and eat from the ground is the native #panda_eats_from_ground tag. */
@Mixin(Panda.class)
public abstract class PandaGroundFoodMixin {
    @ModifyExpressionValue(method = "lambda$static$0", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;is(Lnet/minecraft/world/item/Item;)Z", ordinal = 0))
    private static boolean vbp$groundFoodTag(boolean bamboo, @Local(ordinal = 0) ItemStack stack) {
        return ParityConfig.NATIVE_MOB_DATA.get() ? stack.is(CollarTags.PANDA_EATS_FROM_GROUND) : bamboo;
    }

    @ModifyExpressionValue(method = "lambda$static$0", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;is(Lnet/minecraft/world/item/Item;)Z", ordinal = 1))
    private static boolean vbp$noSeparateCake(boolean cake) {
        return !ParityConfig.NATIVE_MOB_DATA.get() && cake;
    }

    @Inject(method = "isFoodOrCake", at = @At("HEAD"), cancellable = true)
    private void vbp$foodOrCakeTag(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (ParityConfig.NATIVE_MOB_DATA.get()) {
            cir.setReturnValue(stack.is(CollarTags.PANDA_EATS_FROM_GROUND));
        }
    }
}
