package com.coolfreeze23.vbparity.systems.core.mixin;

import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ServerLevel.class)
public interface ServerLevelEmptyTimeAccessor {
    @Accessor("emptyTime")
    int vbp$emptyTime();

    @Accessor("emptyTime")
    void vbp$setEmptyTime(int ticks);
}
