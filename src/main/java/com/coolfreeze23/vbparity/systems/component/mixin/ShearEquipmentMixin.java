package com.coolfreeze23.vbparity.systems.component.mixin;

import com.coolfreeze23.vbparity.systems.component.NativeEquip;
import com.coolfreeze23.vbparity.systems.component.type.Equippable;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityAttachment;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Leashable;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Native {@code Mob.attemptToShearEquipment}: shears take worn equipment whose {@code equippable} says
 * {@code can_be_sheared} off a mob that carries no rider (not while sneaking), drop it and play its shearing sound.
 * Leashed mobs are left to the leash-shearing code, which natively comes first.
 */
@Mixin(Entity.class)
public abstract class ShearEquipmentMixin {
    @Inject(method = "interact", at = @At("HEAD"), cancellable = true)
    private void vbp$shearEquipment(Player player, InteractionHand hand, CallbackInfoReturnable<InteractionResult> cir) {
        Entity self = (Entity) (Object) this;
        ItemStack held = player.getItemInHand(hand);
        if (!(self instanceof Mob mob) || !held.is(Items.SHEARS) || mob.isVehicle() || player.isSecondaryUseActive()
            || self instanceof Leashable leashable && leashable.isLeashed()
            || self instanceof net.minecraft.world.entity.animal.Wolf wolf && !wolf.isOwnedBy(player)) {
            return;
        }
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            ItemStack worn = mob.getItemBySlot(slot);
            Equippable equippable = NativeEquip.equippable(worn);
            if (equippable != null && equippable.canBeSheared()
                && (!EnchantmentHelper.has(worn, EnchantmentEffectComponents.PREVENT_ARMOR_CHANGE) || player.isCreative())) {
                held.hurtAndBreak(1, player, net.minecraft.world.entity.LivingEntity.getSlotForHand(hand));
                Vec3 offset = mob.getAttachments().get(EntityAttachment.PASSENGER, 0, mob.getYRot());
                mob.setItemSlot(slot, ItemStack.EMPTY);
                mob.gameEvent(GameEvent.SHEAR, player);
                if (mob.level() instanceof ServerLevel) {
                    mob.spawnAtLocation(worn, (float) offset.y);
                    com.coolfreeze23.vbparity.mayhem.MayhemParity.shearedEquipment(player, worn, mob);
                }
                mob.playSound(equippable.shearingSound().value());
                cir.setReturnValue(InteractionResult.SUCCESS);
                return;
            }
        }
    }
}
