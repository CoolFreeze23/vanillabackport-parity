package com.coolfreeze23.vbparity.lclient.client;

import com.blackgear.vanillabackport.common.api.extensions.entity.arms.ArmPoses;
import com.blackgear.vanillabackport.common.api.extensions.entity.arms.ItemUseAnimations;
import com.blackgear.vanillabackport.common.level.components.SwingAnimation;
import com.blackgear.vanillabackport.common.level.components.SwingAnimationType;
import com.blackgear.vanillabackport.core.data.tags.ModItemTags;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.UseAnim;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;

/**
 * Native 26.2 {@code AvatarRenderer.getArmPose} (players and mannequins). Order as native: an empty hand, then a charged
 * crossbow while not swinging, then the use-item poses (VB's {@code REAL_SPEAR} use gives SPEAR), then SPEAR for an
 * item whose {@code swing_animation} is {@code stab} while the avatar swings (either hand) or any item in
 * {@code #minecraft:spears}, else ITEM. NeoForge's item arm-pose hook still decides where native would say ITEM.
 */
public final class NativeArmPose {
    private NativeArmPose() {
    }

    public static HumanoidModel.ArmPose forHand(LivingEntity avatar, InteractionHand hand) {
        ItemStack stack = avatar.getItemInHand(hand);
        if (stack.isEmpty()) {
            return HumanoidModel.ArmPose.EMPTY;
        }
        if (!avatar.swinging && stack.is(Items.CROSSBOW) && CrossbowItem.isCharged(stack)) {
            return HumanoidModel.ArmPose.CROSSBOW_HOLD;
        }
        if (avatar.getUsedItemHand() == hand && avatar.getUseItemRemainingTicks() > 0) {
            UseAnim anim = stack.getUseAnimation();
            if (anim == UseAnim.BLOCK) {
                return HumanoidModel.ArmPose.BLOCK;
            }
            if (anim == UseAnim.BOW) {
                return HumanoidModel.ArmPose.BOW_AND_ARROW;
            }
            if (anim == UseAnim.SPEAR) {
                return HumanoidModel.ArmPose.THROW_SPEAR;
            }
            if (anim == UseAnim.CROSSBOW) {
                return HumanoidModel.ArmPose.CROSSBOW_CHARGE;
            }
            if (anim == UseAnim.SPYGLASS) {
                return HumanoidModel.ArmPose.SPYGLASS;
            }
            if (anim == UseAnim.TOOT_HORN) {
                return HumanoidModel.ArmPose.TOOT_HORN;
            }
            if (anim == UseAnim.BRUSH) {
                return HumanoidModel.ArmPose.BRUSH;
            }
            if (anim == ItemUseAnimations.REAL_SPEAR.get()) {
                return ArmPoses.SPEAR.get();
            }
        }
        if (avatar.swinging && SwingAnimation.get(stack).type() == SwingAnimationType.STAB || stack.is(ModItemTags.SPEARS)) {
            return ArmPoses.SPEAR.get();
        }
        HumanoidModel.ArmPose hook = IClientItemExtensions.of(stack).getArmPose(avatar, hand, stack);
        return hook != null ? hook : HumanoidModel.ArmPose.ITEM;
    }

    /** Native per-arm pose: a two-handed main-hand pose leaves the off hand EMPTY or ITEM. */
    public static HumanoidModel.ArmPose forArm(LivingEntity avatar, HumanoidArm arm) {
        HumanoidModel.ArmPose main = forHand(avatar, InteractionHand.MAIN_HAND);
        if (avatar.getMainArm() == arm) {
            return main;
        }
        if (main.isTwoHanded()) {
            return avatar.getOffhandItem().isEmpty() ? HumanoidModel.ArmPose.EMPTY : HumanoidModel.ArmPose.ITEM;
        }
        return forHand(avatar, InteractionHand.OFF_HAND);
    }
}
