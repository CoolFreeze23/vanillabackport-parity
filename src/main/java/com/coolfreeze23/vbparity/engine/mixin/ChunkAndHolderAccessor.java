package com.coolfreeze23.vbparity.engine.mixin;

import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(targets = "net.minecraft.server.level.ServerChunkCache$ChunkAndHolder")
public interface ChunkAndHolderAccessor {
    @Accessor("chunk")
    LevelChunk vbp$chunk();
}
