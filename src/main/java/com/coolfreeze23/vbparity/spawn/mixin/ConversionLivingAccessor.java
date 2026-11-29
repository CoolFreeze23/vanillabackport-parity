package com.coolfreeze23.vbparity.spawn.mixin;

import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(LivingEntity.class)
public interface ConversionLivingAccessor {
    @Accessor("lastHurtByPlayerTime")
    int vbp$getLastHurtByPlayerTime();

    @Accessor("lastHurtByPlayerTime")
    void vbp$setLastHurtByPlayerTime(int time);
}
