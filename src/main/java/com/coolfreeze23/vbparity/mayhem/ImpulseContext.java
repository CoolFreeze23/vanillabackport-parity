package com.coolfreeze23.vbparity.mayhem;

import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * TPHYS-CE02: native LivingEntity's impulse context (impact position and post-impulse grace time), which 1.21.1 keeps on
 * Player only. Mixed into every LivingEntity; players keep their own 1.21.1 fields, so this is only used for non-players.
 */
public interface ImpulseContext {
    void vbparity$applyPostImpulseGraceTime(int ticks);

    int vbparity$impulseGraceTime();

    @Nullable
    Vec3 vbparity$impulseImpactPos();

    /** Native setIgnoreFallDamageFromCurrentImpulse(true, pos): grace time at least 40 ticks, impact position set. */
    void vbparity$setIgnoreFallDamageFromCurrentImpulse(Vec3 impactPos);
}
