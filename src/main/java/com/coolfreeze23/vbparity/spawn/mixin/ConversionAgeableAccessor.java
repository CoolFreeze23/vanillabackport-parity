package com.coolfreeze23.vbparity.spawn.mixin;

import net.minecraft.world.entity.AgeableMob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(AgeableMob.class)
public interface ConversionAgeableAccessor {
    @Accessor("forcedAge")
    int vbp$getForcedAge();

    @Accessor("forcedAge")
    void vbp$setForcedAge(int age);

    @Accessor("forcedAgeTimer")
    int vbp$getForcedAgeTimer();

    @Accessor("forcedAgeTimer")
    void vbp$setForcedAgeTimer(int timer);
}
