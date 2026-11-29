package com.coolfreeze23.vbparity.systems.entity.mixin;

import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(AbstractFurnaceBlockEntity.class)
public interface FurnaceDurationAccessor {
    @Accessor("litDuration")
    int vbp$litDuration();

    @Accessor("litDuration")
    void vbp$setLitDuration(int duration);
}
