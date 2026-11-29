package com.coolfreeze23.vbparity.vblocks.mixin;

import it.unimi.dsi.fastutil.longs.Long2ByteMap;
import net.minecraft.server.level.TickingTracker;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(TickingTracker.class)
public interface TickingTrackerAccessor {
    @Accessor("chunks")
    Long2ByteMap vbp$chunks();
}
