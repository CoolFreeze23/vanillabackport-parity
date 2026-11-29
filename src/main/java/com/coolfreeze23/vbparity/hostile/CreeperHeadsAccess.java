package com.coolfreeze23.vbparity.hostile;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;

/** Added to {@code Creeper} by {@code CreeperHeadsMixin}. */
public interface CreeperHeadsAccess {
    void vbp$dropChargedHead(ServerLevel level, LivingEntity victim, DamageSource source);
}
