package com.coolfreeze23.vbparity.sweep.env.mixin;

import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Level.class)
public interface LevelSkyDarkenAccessor {
    @Accessor("skyDarken")
    void vbparity$setSkyDarken(int skyDarken);
}
