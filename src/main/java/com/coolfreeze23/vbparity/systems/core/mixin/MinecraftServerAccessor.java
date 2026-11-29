package com.coolfreeze23.vbparity.systems.core.mixin;

import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(MinecraftServer.class)
public interface MinecraftServerAccessor {
    @Accessor("ticksUntilAutosave")
    void vbp$setTicksUntilAutosave(int ticks);

    @Invoker("computeNextAutosaveInterval")
    int vbp$computeNextAutosaveInterval();
}
