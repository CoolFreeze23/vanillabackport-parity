package com.coolfreeze23.vbparity.hostile;

import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.event.entity.player.PlayerSpawnPhantomsEvent;

/**
 * HOS-C17: the phantom spawn event posted without NeoForge's early group-size roll. Listeners see a count of 1 until
 * one sets it; {@link #countSet()} tells whether one did.
 */
public final class NativePhantomCountEvent extends PlayerSpawnPhantomsEvent {
    private boolean countSet;

    public NativePhantomCountEvent(Player player) {
        super(player, 1);
    }

    @Override
    public void setPhantomsToSpawn(int phantomsToSpawn) {
        this.countSet = true;
        super.setPhantomsToSpawn(phantomsToSpawn);
    }

    public boolean countSet() {
        return this.countSet;
    }
}
