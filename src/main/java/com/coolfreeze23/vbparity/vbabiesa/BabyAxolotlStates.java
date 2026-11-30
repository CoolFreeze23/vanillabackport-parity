package com.coolfreeze23.vbparity.vbabiesa;

import net.minecraft.world.entity.AnimationState;

/** Native 26.2 Axolotl baby animation states, kept on the client entity by AxolotlBabyAnimationMixin. */
public interface BabyAxolotlStates {
    AnimationState vbp$swim();

    AnimationState vbp$walk();

    AnimationState vbp$walkUnderWater();

    AnimationState vbp$idleUnderWater();

    AnimationState vbp$idleUnderWaterOnGround();

    AnimationState vbp$idleOnGround();

    AnimationState vbp$playDead();
}
