package com.coolfreeze23.vbparity.engine.mixin;

import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Entity.class)
public interface EntityFirstTickAccessor {
    @Accessor("firstTick")
    boolean vbp$firstTick();
}
