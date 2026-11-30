package com.coolfreeze23.vbparity.rdata;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Native ServerPlayer {@code currentExplosionImpactPos} / {@code currentExplosionCause} (DATA-A05). */
public interface ExplosionImpactAccess {
    @Nullable
    Vec3 vbp$explosionImpactPos();

    @Nullable
    Entity vbp$explosionCause();

    void vbp$setExplosion(@Nullable Vec3 pos, @Nullable Entity cause);
}
