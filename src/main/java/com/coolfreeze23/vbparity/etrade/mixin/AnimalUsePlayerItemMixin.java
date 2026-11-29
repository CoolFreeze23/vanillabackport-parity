package com.coolfreeze23.vbparity.etrade.mixin;

import com.coolfreeze23.vbparity.etrade.WolfFood;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * AI-VAR-D3: native Mob.usePlayerItem hands back the use remainder (rabbit stew's bowl) when a wolf is fed to breed or
 * to grow. Scoped to wolves: other animals keep 1.21.1's plain consume.
 */
@Mixin(Animal.class)
public abstract class AnimalUsePlayerItemMixin {
    @WrapOperation(method = "usePlayerItem", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/item/ItemStack;consume(ILnet/minecraft/world/entity/LivingEntity;)V"))
    private void vbp$wolfRemainder(ItemStack stack, int amount, LivingEntity entity, Operation<Void> original,
                                   @Local(argsOnly = true) Player player, @Local(argsOnly = true) InteractionHand hand) {
        if ((Object) this instanceof Wolf && WolfFood.on()) {
            WolfFood.usePlayerItem(player, hand, stack, () -> original.call(stack, amount, entity));
        } else {
            original.call(stack, amount, entity);
        }
    }
}
