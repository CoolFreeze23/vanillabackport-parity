package com.coolfreeze23.vbparity.hostile;

import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.world.level.dimension.end.DragonRespawnAnimation;

/** Added to {@code EndDragonFight} by {@code EndDragonFightMixin}: the respawn state that 1.21.1 does not save. */
public interface DragonFightAccess {
    @Nullable
    DragonRespawnAnimation vbp$respawnStage();

    int vbp$respawnTime();

    List<UUID> vbp$respawnCrystalIds();

    /** Restores a saved respawn sequence (stage, time and crystal UUIDs); the crystals are looked up while it ticks. */
    void vbp$restoreRespawn(DragonRespawnAnimation stage, int time, List<UUID> crystalIds);
}
