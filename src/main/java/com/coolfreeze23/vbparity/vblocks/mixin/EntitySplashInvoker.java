package com.coolfreeze23.vbparity.vblocks.mixin;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Entity.class)
public interface EntitySplashInvoker {
    @Invoker("getSwimSplashSound")
    SoundEvent vbp$getSwimSplashSound();
}
