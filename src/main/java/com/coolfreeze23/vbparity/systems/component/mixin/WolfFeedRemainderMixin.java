package com.coolfreeze23.vbparity.systems.component.mixin;

import com.coolfreeze23.vbparity.systems.component.NativeComponents;
import com.coolfreeze23.vbparity.systems.component.NativeUse;
import com.coolfreeze23.vbparity.systems.component.type.SimpleComponents.UseRemainder;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Native {@code TamableAnimal.feed} goes through {@code Mob.usePlayerItem}, which leaves the item's {@code use_remainder}
 * (the rabbit stew's bowl). The default stew food no longer carries a container, so the remainder comes from the
 * component here (a food that still names one is left to the wolf food code).
 */
@Mixin(Wolf.class)
public abstract class WolfFeedRemainderMixin {
    @WrapOperation(method = "mobInteract", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/item/ItemStack;consume(ILnet/minecraft/world/entity/LivingEntity;)V", ordinal = 0))
    private void vbp$useRemainder(ItemStack stack, int amount, LivingEntity entity, Operation<Void> original,
                                  @Local(argsOnly = true) Player player, @Local(argsOnly = true) InteractionHand hand) {
        UseRemainder remainder = NativeComponents.get(stack, NativeComponents.USE_REMAINDER);
        FoodProperties food = stack.get(DataComponents.FOOD);
        int before = stack.getCount();
        original.call(stack, amount, entity);
        if (remainder != null && (food == null || food.usingConvertsTo().isEmpty())) {
            player.setItemInHand(hand, remainder.convertIntoRemainder(stack, before, player.hasInfiniteMaterials(),
                extra -> NativeUse.handleExtra(player, extra)));
        }
    }
}
