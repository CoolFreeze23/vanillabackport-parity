package com.coolfreeze23.vbparity.systems.entity;

/** Read access to the native TNT explosion values added to PrimedTnt and MinecartTNT (SYS-32). */
public interface NativeTntPower {
    float vbp$explosionPower();

    default float vbp$explosionSpeedFactor() {
        return 1.0F;
    }
}
