package com.coolfreeze23.vbparity.rdata;

import net.minecraft.world.entity.LivingEntity;

/** The effect-removal batch depth that {@code EffectsChangedBatchMixin} adds to LivingEntity (DATA-A08). */
public interface EffectBatchAccess {
    int vbp$effectBatch();

    static boolean inBatch(LivingEntity entity) {
        return ((EffectBatchAccess) entity).vbp$effectBatch() > 0;
    }
}
