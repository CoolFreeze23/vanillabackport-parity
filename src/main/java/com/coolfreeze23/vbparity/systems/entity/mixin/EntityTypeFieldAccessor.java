package com.coolfreeze23.vbparity.systems.entity.mixin;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Lets an old-type boat or potion take its native type before it joins a level (SYS-30). */
@Mixin(Entity.class)
public interface EntityTypeFieldAccessor {
    @Mutable
    @Accessor("type")
    void vbp$setType(EntityType<?> type);
}
