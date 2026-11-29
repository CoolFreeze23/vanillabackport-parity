package com.coolfreeze23.vbparity.etrade.mixin;

import com.coolfreeze23.vbparity.etrade.WolfFood;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** AI-VAR-D3: native wolf food (fish and rabbit stew) and the healing feed's use remainder (the stew's bowl). */
@Mixin(Wolf.class)
public abstract class WolfFoodMixin {
    @ModifyReturnValue(method = "isFood", at = @At("RETURN"))
    private boolean vbp$nativeWolfFood(boolean isFood, ItemStack stack) {
        return isFood && (WolfFood.on() || !stack.is(WolfFood.NATIVE_ADDITIONS));
    }

    /** The tamed-wolf heal ({@code heal(2 * nutrition)}): native TamableAnimal.feed consumes through usePlayerItem. */
    @WrapOperation(method = "mobInteract", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/item/ItemStack;consume(ILnet/minecraft/world/entity/LivingEntity;)V", ordinal = 0))
    private void vbp$feedRemainder(ItemStack stack, int amount, LivingEntity entity, Operation<Void> original,
                                   @Local(argsOnly = true) Player player, @Local(argsOnly = true) InteractionHand hand) {
        if (WolfFood.on()) {
            WolfFood.usePlayerItem(player, hand, stack, () -> original.call(stack, amount, entity));
        } else {
            original.call(stack, amount, entity);
        }
    }
}
