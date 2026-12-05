package com.coolfreeze23.vbparity.lclient.client;

import com.blackgear.vanillabackport.common.level.components.SwingAnimation;
import com.blackgear.vanillabackport.common.level.components.SwingAnimationType;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;

/** Native 26.2 ArmedEntityRenderState attack arm and swing animation type. */
public final class NativeSwing {
    private NativeSwing() {
    }

    /** Native: the main arm unless the off hand swung (1.21.1 took the off arm while no hand had swung yet). */
    public static HumanoidArm attackArm(LivingEntity entity) {
        HumanoidArm main = entity.getMainArm();
        return entity.swingingArm != InteractionHand.OFF_HAND ? main : main.getOpposite();
    }

    /** Native itemStack.getSwingAnimation().type() of the item held by the attack arm. */
    public static SwingAnimationType swingType(LivingEntity entity) {
        HumanoidArm arm = attackArm(entity);
        return SwingAnimation.get(arm == entity.getMainArm() ? entity.getMainHandItem() : entity.getOffhandItem()).type();
    }
}
