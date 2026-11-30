package com.coolfreeze23.vbparity.sweep.env.mixin;

import net.minecraft.world.level.biome.AmbientParticleSettings;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(AmbientParticleSettings.class)
public interface AmbientParticleSettingsAccessor {
    @Accessor("probability")
    float vbparity$probability();
}
