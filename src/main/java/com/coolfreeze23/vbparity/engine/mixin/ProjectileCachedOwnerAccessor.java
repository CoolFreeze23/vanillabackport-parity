package com.coolfreeze23.vbparity.engine.mixin;

import javax.annotation.Nullable;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.Projectile;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Projectile.class)
public interface ProjectileCachedOwnerAccessor {
    @Accessor("cachedOwner")
    void vbp$setCachedOwner(@Nullable Entity owner);
}
