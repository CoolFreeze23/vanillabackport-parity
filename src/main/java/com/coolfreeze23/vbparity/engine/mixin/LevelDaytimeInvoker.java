package com.coolfreeze23.vbparity.engine.mixin;

import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** NeoForge's per-tick day-time step (day-time rate and fraction). */
@Mixin(Level.class)
public interface LevelDaytimeInvoker {
    @Invoker(value = "advanceDaytime", remap = false)
    long vbp$advanceDaytime();
}
