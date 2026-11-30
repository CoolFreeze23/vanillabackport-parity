package com.coolfreeze23.vbparity.vadult;

import net.minecraft.util.Mth;

/**
 * Native {@code BinaryAnimator(10, EasingType.IN_OUT_SINE)}: counts up while active, down while not, factor eased with
 * in-out sine. The axolotl keeps four of them (playing dead, in water, on ground, moving).
 */
public final class AxolotlAnimators {
    public static final int PLAYING_DEAD = 0;
    public static final int IN_WATER = 1;
    public static final int ON_GROUND = 2;
    public static final int MOVING = 3;
    private static final int LENGTH = 10;
    private final int[] ticks = new int[4];
    private final int[] ticksOld = new int[4];

    public void tick(int which, boolean active) {
        this.ticksOld[which] = this.ticks[which];
        if (active) {
            if (this.ticks[which] < LENGTH) {
                this.ticks[which]++;
            }
        } else if (this.ticks[which] > 0) {
            this.ticks[which]--;
        }
    }

    public float factor(int which, float partialTick) {
        float f = Mth.lerp(partialTick, (float) this.ticksOld[which], (float) this.ticks[which]) / LENGTH;
        return -(Mth.cos((float) Math.PI * f) - 1.0F) / 2.0F;
    }

    public interface Holder {
        AxolotlAnimators vbp$animators();
    }
}
