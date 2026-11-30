package com.coolfreeze23.vbparity.engine.mixin;

import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.PlayerMap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ChunkMap.class)
public interface ChunkMapPlayersAccessor {
    @Accessor("playerMap")
    PlayerMap vbp$playerMap();
}
