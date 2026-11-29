package com.coolfreeze23.vbparity.animals.tame.mixin;

import com.coolfreeze23.vbparity.misc.EquipmentShearing;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * PAS-TN-10: native wolves lose their armour through the generic equipment shearing (Entity.interact before
 * mobInteract): only minecraft:shears, only the owner, not while sneaking (that toggles sitting), with the shear game
 * event and the drop at the passenger point. The 1.21.1 tool-ability branch is switched off.
 */
@Mixin(Wolf.class)
public abstract class WolfArmorShearingMixin {
    @Inject(method = "mobInteract", at = @At("HEAD"), cancellable = true)
    private void vbp$nativeShearing(Player player, InteractionHand hand, CallbackInfoReturnable<InteractionResult> cir) {
        if (!ParityConfig.NATIVE_WOLF_ARMOR_SHEARING.get()) {
            return;
        }
        Wolf self = (Wolf) (Object) this;
        ItemStack held = player.getItemInHand(hand);
        if (held.is(Items.SHEARS) && self.isOwnedBy(player) && !player.isSecondaryUseActive()
            && EquipmentShearing.attemptToShearEquipment(self, player, hand, held)) {
            cir.setReturnValue(InteractionResult.sidedSuccess(self.level().isClientSide()));
        }
    }

    @ModifyExpressionValue(method = "mobInteract", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;canPerformAction(Lnet/neoforged/neoforge/common/ItemAbility;)Z"))
    private boolean vbp$noToolAbilityBranch(boolean canPerform) {
        return canPerform && !ParityConfig.NATIVE_WOLF_ARMOR_SHEARING.get();
    }
}
