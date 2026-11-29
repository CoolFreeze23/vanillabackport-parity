package com.coolfreeze23.vbparity.vmodels.rabbit;

import net.minecraft.world.entity.AnimationState;

/** The native Rabbit animation states (hopAnimationState, idleHeadTiltAnimationState), added to 1.21.1 rabbits. */
public interface RabbitAnimations {
    AnimationState vbp$hopAnimationState();

    AnimationState vbp$idleHeadTiltAnimationState();

    /** Native Rabbit.setupAnimationStates, run on the client at the end of baseTick. */
    void vbp$setupAnimationStates();
}
