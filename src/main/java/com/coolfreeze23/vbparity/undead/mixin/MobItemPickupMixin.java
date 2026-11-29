package com.coolfreeze23.vbparity.undead.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.undead.UndeadParity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.WitherSkeleton;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * HOS-Z04: native Mob.canReplaceCurrentItem compares armour by ARMOR then ARMOR_TOUGHNESS and main-hand weapons by the
 * mob's preferred-weapon tag, then attack damage, then canReplaceEqualItem (enchantments, damage, name). 1.21.1 decides
 * by item class (SwordItem, BowItem, CrossbowItem, ArmorItem, DiggerItem): a skeleton swaps its bow for any sword, a
 * zombie never takes an axe, a drowned never takes a tool. Native WitherSkeleton.canHoldItem refuses
 * #wither_skeleton_disliked_weapons (bow, crossbow). The one canReplaceCurrentItem hook; it also takes the spear swaps
 * (AI-SPR-D1) whatever the switch says, see UndeadParity.nativeItemPickup.
 */
@Mixin(Mob.class)
public abstract class MobItemPickupMixin {
    @Inject(method = "canReplaceCurrentItem(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;)Z", at = @At("HEAD"), cancellable = true)
    private void vbp$nativeCompare(ItemStack candidate, ItemStack existing, CallbackInfoReturnable<Boolean> cir) {
        if (UndeadParity.nativeItemPickup(candidate, existing)) {
            cir.setReturnValue(UndeadParity.canReplaceCurrentItem((Mob) (Object) this, candidate, existing));
        }
    }

    @Inject(method = "canHoldItem", at = @At("HEAD"), cancellable = true)
    private void vbp$witherSkeletonDislikes(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if ((Object) this instanceof WitherSkeleton && stack.is(UndeadParity.WITHER_SKELETON_DISLIKED_WEAPONS)
            && UndeadParity.on(ParityConfig.NATIVE_MOB_ITEM_PICKUP)) {
            cir.setReturnValue(false);
        }
    }
}
