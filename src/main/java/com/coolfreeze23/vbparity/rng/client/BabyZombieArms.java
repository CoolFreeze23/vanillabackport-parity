package com.coolfreeze23.vbparity.rng.client;

import com.blackgear.vanillabackport.common.level.components.SwingAnimation;
import com.blackgear.vanillabackport.common.level.components.SwingAnimationType;
import com.coolfreeze23.vbparity.rng.NativeMth;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.client.model.AnimationUtils;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.LivingEntity;

/**
 * Native AnimationUtils.animateZombieArms (switch native_baby_zombie_arms): a baby zombie (zombie, husk, drowned,
 * zombie villager, zombified piglin) holding something in its main hand does not raise its arms: arm drop 0 and the
 * attack swing un-negated ({@code raiseArms = !isBaby || mainHand empty}). STAB swings only bob, as before.
 */
public final class BabyZombieArms {
    private BabyZombieArms() {
    }

    /** True when it animated the arms natively; false means: run the 1.21.1 / VB path. */
    public static boolean animate(LivingEntity entity, ModelPart leftArm, ModelPart rightArm, float attackTime, float ageInTicks) {
        if (!entity.isBaby() || entity.getMainHandItem().isEmpty() || !ParityConfig.NATIVE_BABY_ZOMBIE_ARMS.get()) {
            return false;
        }
        SwingAnimation swing = SwingAnimation.get(entity.getMainHandItem());
        if (swing != null && swing.type() == SwingAnimationType.STAB) {
            return false;
        }
        float attackYRotModifier = -NativeMth.sin(attackTime * (float) Math.PI);
        float attackXRotModifier = NativeMth.sin((1.0F - (1.0F - attackTime) * (1.0F - attackTime)) * (float) Math.PI);
        float xRot = 0.0F + attackYRotModifier * 1.2F - attackXRotModifier * 0.4F;
        float yRot = 0.1F - attackYRotModifier * 0.6F;
        rightArm.xRot = xRot;
        rightArm.yRot = yRot;
        rightArm.zRot = 0.0F;
        leftArm.xRot = xRot;
        leftArm.yRot = -yRot;
        leftArm.zRot = 0.0F;
        AnimationUtils.bobArms(rightArm, leftArm, ageInTicks);
        return true;
    }
}
