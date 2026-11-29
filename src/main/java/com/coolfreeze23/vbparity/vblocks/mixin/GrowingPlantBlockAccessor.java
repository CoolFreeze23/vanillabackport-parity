package com.coolfreeze23.vbparity.vblocks.mixin;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.GrowingPlantBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;
import net.minecraft.world.level.block.Block;

@Mixin(GrowingPlantBlock.class)
public interface GrowingPlantBlockAccessor {
    @Accessor("growthDirection")
    Direction vbp$growthDirection();

    @Invoker("getBodyBlock")
    Block vbp$getBodyBlock();
}
