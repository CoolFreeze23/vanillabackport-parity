package com.coolfreeze23.vbparity.player;

/** VP-HX13: the current game's Entity.shouldPlayLavaHurtSound, overridden by item entities (every 10th tick or on death). */
public interface LavaSound {
    boolean vbp$shouldPlayLavaHurtSound();
}
