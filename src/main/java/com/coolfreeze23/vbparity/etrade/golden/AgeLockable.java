package com.coolfreeze23.vbparity.etrade.golden;

/** Native age lock state ({@code AgeableMob} and {@code Tadpole}: synced {@code AGE_LOCKED}, {@code ageLockParticleTimer}). */
public interface AgeLockable {
    boolean vbp$isAgeLocked();

    void vbp$setAgeLocked(boolean locked);

    int vbp$ageLockParticleTimer();

    void vbp$setAgeLockParticleTimer(int ticks);
}
