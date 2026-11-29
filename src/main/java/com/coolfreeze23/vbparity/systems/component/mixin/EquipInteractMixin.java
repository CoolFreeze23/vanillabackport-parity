package com.coolfreeze23.vbparity.systems.component.mixin;

import com.coolfreeze23.vbparity.systems.component.NativeEquip;
import com.coolfreeze23.vbparity.systems.component.type.Equippable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Native {@code ItemStack.interactLivingEntity}: an {@code equip_on_interact} item is put on the clicked entity (equipOnTarget). */
@Mixin(ItemStack.class)
public abstract class EquipInteractMixin {
    @Inject(method = "interactLivingEntity", at = @At("HEAD"), cancellable = true)
    private void vbp$equipOnInteract(Player player, LivingEntity target, InteractionHand hand, CallbackInfoReturnable<InteractionResult> cir) {
        ItemStack self = (ItemStack) (Object) this;
        Equippable equippable = NativeEquip.equippable(self);
        if (equippable == null || !equippable.equipOnInteract() || equippable.equipmentSlot() == null) {
            return;
        }
        EquipmentSlot slot = equippable.equipmentSlot();
        if (target.canUseSlot(slot) && equippable.canBeEquippedBy(target.getType()) && target.getItemBySlot(slot).isEmpty() && target.isAlive()) {
            if (!player.level().isClientSide()) {
                target.setItemSlot(slot, self.split(1));
                if (target instanceof Mob mob) {
                    mob.setGuaranteedDrop(slot);
                }
            }
            cir.setReturnValue(InteractionResult.sidedSuccess(player.level().isClientSide()));
        }
    }
}
