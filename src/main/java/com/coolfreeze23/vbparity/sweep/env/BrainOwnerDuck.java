package com.coolfreeze23.vbparity.sweep.env;

import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

/** The entity a Brain belongs to (stamped by {@code mixin.LivingEntityBrainOwnerMixin} when the brain is fetched). */
public interface BrainOwnerDuck {
    @Nullable
    LivingEntity vbparity$owner();

    void vbparity$setOwner(LivingEntity owner);
}
