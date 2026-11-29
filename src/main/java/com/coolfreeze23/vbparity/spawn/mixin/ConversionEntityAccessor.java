package com.coolfreeze23.vbparity.spawn.mixin;

import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Entity.class)
public interface ConversionEntityAccessor {
    @Accessor("boardingCooldown")
    void vbp$setBoardingCooldown(int cooldown);

    @Invoker("setSharedFlag")
    void vbp$setSharedFlag(int flag, boolean set);
}
