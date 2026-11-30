package com.coolfreeze23.vbparity.engine.mixin;

import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Explosion;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The 1.21.1 explosion's private random (ENG-B06 test). */
@Mixin(Explosion.class)
public interface ExplosionRandomAccessor {
    @Accessor("random")
    RandomSource vbp$random();
}
