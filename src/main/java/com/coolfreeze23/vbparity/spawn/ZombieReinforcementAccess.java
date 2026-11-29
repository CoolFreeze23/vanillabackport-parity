package com.coolfreeze23.vbparity.spawn;

import net.minecraft.world.entity.monster.Zombie;
import org.jetbrains.annotations.Nullable;

/** The reinforcement a zombie created on its last reinforcement call (whether or not it found a place for it). */
public interface ZombieReinforcementAccess {
    @Nullable
    Zombie vbp$lastReinforcement();
}
