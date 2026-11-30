package com.coolfreeze23.vbparity.vhand.mixin.client;

import com.blackgear.vanillabackport.common.level.components.SwingAnimation;
import com.blackgear.vanillabackport.common.level.components.SwingAnimationType;
import com.coolfreeze23.vbparity.vhand.NativeHand;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.UseAnim;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Native ItemInHandRenderer.submitArmWithItem / tick where 1.21.1 draws something else:
 * <ul>
 *   <li>use animations without a 1.21.1 case (toot_horn, spyglass, crossbow on a non-crossbow item) still get the
 *   normal arm transform (native ItemUseAnimation.hasCustomArmTransform is false for them), so a goat horn being blown
 *   is held in the hand instead of floating at the camera;</li>
 *   <li>blocking with an item that is not a shield (blocks_attacks) uses the native raised-weapon pose;</li>
 *   <li>swing_animation type none: no first-person swing;</li>
 *   <li>an item is drawn as a map when it has a map_id component (not when it is a MapItem);</li>
 *   <li>a change of damage only does not replay the equip animation (minecraft:damage ignores the swap animation).</li>
 * </ul>
 */
@Mixin(ItemInHandRenderer.class)
public abstract class ItemInHandRendererNativeMixin {
    @Shadow
    private void applyItemArmTransform(PoseStack poseStack, HumanoidArm hand, float equippedProg) {
        throw new AssertionError();
    }

    @Inject(method = "renderArmWithItem",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;getUseAnimation()Lnet/minecraft/world/item/UseAnim;", ordinal = 0))
    private void vbp$defaultArmTransform(AbstractClientPlayer player, float partialTicks, float pitch, InteractionHand hand, float swingProgress,
                                         ItemStack stack, float equippedProgress, PoseStack poseStack, MultiBufferSource buffer, int light,
                                         CallbackInfo ci, @Local(ordinal = 0) HumanoidArm arm) {
        if (!NativeHand.on()) {
            return;
        }
        UseAnim anim = stack.getUseAnimation();
        if (anim == UseAnim.TOOT_HORN || anim == UseAnim.SPYGLASS || anim == UseAnim.CROSSBOW) {
            this.applyItemArmTransform(poseStack, arm, equippedProgress);
        }
    }

    /** Native case BLOCK: {@code if (!(item instanceof ShieldItem)) { translate; rotate x, y, z }} after the arm transform. */
    @Inject(method = "renderArmWithItem",
        at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/ItemInHandRenderer;applyItemArmTransform(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/world/entity/HumanoidArm;F)V",
            ordinal = 4, shift = At.Shift.AFTER))
    private void vbp$weaponBlockPose(AbstractClientPlayer player, float partialTicks, float pitch, InteractionHand hand, float swingProgress,
                                     ItemStack stack, float equippedProgress, PoseStack poseStack, MultiBufferSource buffer, int light,
                                     CallbackInfo ci, @Local(ordinal = 0) HumanoidArm arm) {
        if (!NativeHand.on() || stack.getItem() instanceof ShieldItem || stack.getUseAnimation() != UseAnim.BLOCK) {
            return;
        }
        int invert = arm == HumanoidArm.RIGHT ? 1 : -1;
        poseStack.translate(invert * -0.14142136F, 0.08F, 0.14142136F);
        poseStack.mulPose(Axis.XP.rotationDegrees(-102.25F));
        poseStack.mulPose(Axis.YP.rotationDegrees(invert * 13.365F));
        poseStack.mulPose(Axis.ZP.rotationDegrees(invert * 78.05F));
    }

    private static boolean vbp$noSwing(ItemStack stack) {
        return NativeHand.on() && SwingAnimation.get(stack).type() == SwingAnimationType.NONE;
    }

    /** The swing translation of the idle branch (native calls swingArm only for type whack). */
    @WrapOperation(method = "renderArmWithItem",
        at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;translate(FFF)V", ordinal = 12))
    private void vbp$noneSwingTranslate(PoseStack instance, float x, float y, float z, Operation<Void> original,
                                        @Local(argsOnly = true) ItemStack stack) {
        if (!vbp$noSwing(stack)) {
            original.call(instance, x, y, z);
        }
    }

    @WrapOperation(method = "renderArmWithItem",
        at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/ItemInHandRenderer;applyItemArmAttackTransform(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/world/entity/HumanoidArm;F)V",
            ordinal = 1))
    private void vbp$noneSwingRotate(ItemInHandRenderer instance, PoseStack poseStack, HumanoidArm arm, float swing, Operation<Void> original,
                                     @Local(argsOnly = true) ItemStack stack) {
        if (!vbp$noSwing(stack)) {
            original.call(instance, poseStack, arm, swing);
        }
    }

    @WrapOperation(method = "renderArmWithItem", constant = @Constant(classValue = MapItem.class))
    private boolean vbp$mapByComponent(Object item, Operation<Boolean> original, @Local(argsOnly = true) ItemStack stack) {
        return NativeHand.on() ? stack.has(DataComponents.MAP_ID) : original.call(item);
    }

    @WrapOperation(method = "tick",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;matches(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;)Z"))
    private boolean vbp$instantReplace(ItemStack visible, ItemStack expected, Operation<Boolean> original) {
        return NativeHand.on() ? NativeHand.sameIgnoringSwapComponents(visible, expected) : original.call(visible, expected);
    }
}
