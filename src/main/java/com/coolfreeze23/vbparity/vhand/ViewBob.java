package com.coolfreeze23.vbparity.vhand;

/**
 * Native ClientAvatarState walk distance and bob of the local player (view bobbing). Natively the walk distance grows
 * by 0.6 x the horizontal position change of every LocalPlayer.move, also while sneaking on the ground (1.21.1 only
 * counts it when the player's movement emits steps, so a sneaking player's view never bobbed), and the bob is updated
 * before the movement of the tick (AbstractClientPlayer.aiStep: updateBob, then Player.aiStep).
 */
public interface ViewBob {
    float vbp$walkDist();

    float vbp$walkDistO();

    float vbp$bob();

    float vbp$bobO();
}
