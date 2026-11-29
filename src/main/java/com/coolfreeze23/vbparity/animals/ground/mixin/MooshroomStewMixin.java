package com.coolfreeze23.vbparity.animals.ground.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.entity.animal.MushroomCow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.SuspiciousEffectHolder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * PAS-FA-14: native brown mooshrooms take any stew ingredient, adults only; other items (and every item for calves)
 * fall through to the normal interaction, so a golden dandelion age-locks a calf.
 */
@Mixin(MushroomCow.class)
public abstract class MooshroomStewMixin {
    @ModifyExpressionValue(method = "mobInteract", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;is(Lnet/minecraft/tags/TagKey;)Z"))
    private boolean vbp$adultStewIngredient(boolean isSmallFlower, @Local(ordinal = 0) ItemStack stack) {
        if (!ParityConfig.NATIVE_MOOSHROOM_STEW.get()) {
            return isSmallFlower;
        }
        return !((MushroomCow) (Object) this).isBaby() && SuspiciousEffectHolder.tryGet(stack.getItem()) != null;
    }
}
