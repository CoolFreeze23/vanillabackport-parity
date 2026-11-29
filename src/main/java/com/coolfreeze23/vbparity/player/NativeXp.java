package com.coolfreeze23.vbparity.player;

import com.coolfreeze23.vbparity.player.mixin.ExperienceOrbInvoker;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.phys.Vec3;

/**
 * The current game's {@code ExperienceOrb.awardWithDirection} (VP-HX06/HX07): orbs start half their size along a rough
 * direction (the face that was hit, or back along a flight path) and their random spread is flipped away from it.
 */
public final class NativeXp {
    private static final ThreadLocal<Vec3> ROUGH = ThreadLocal.withInitial(() -> Vec3.ZERO);

    private NativeXp() {
    }

    /** The rough direction for the orb being constructed on this thread (ZERO when none); clears it. */
    public static Vec3 takeRoughDirection() {
        Vec3 v = ROUGH.get();
        ROUGH.set(Vec3.ZERO);
        return v;
    }

    public static void awardWithDirection(ServerLevel level, Vec3 pos, Vec3 roughDirection, int amount) {
        while (amount > 0) {
            int value = ExperienceOrb.getExperienceValue(amount);
            amount -= value;
            if (!ExperienceOrbInvoker.vbp$tryMergeToExisting(level, pos, value)) {
                ROUGH.set(roughDirection);
                ExperienceOrb orb;
                try {
                    orb = new ExperienceOrb(level, pos.x, pos.y, pos.z, value);
                } finally {
                    ROUGH.set(Vec3.ZERO);
                }
                level.addFreshEntity(orb);
            }
        }
    }
}
