package com.coolfreeze23.vbparity.animals.bee.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.animal.Bee;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Bee.class)
public interface BeeAccess {
    @Accessor("hivePos")
    BlockPos vbp$hivePos();

    @Accessor("hivePos")
    void vbp$setHivePos(BlockPos pos);

    @Accessor("savedFlowerPos")
    BlockPos vbp$savedFlowerPos();

    @Accessor("savedFlowerPos")
    void vbp$setSavedFlowerPos(BlockPos pos);

    @Accessor("remainingCooldownBeforeLocatingNewHive")
    void vbp$setHiveCooldown(int ticks);

    @Accessor("remainingCooldownBeforeLocatingNewFlower")
    void vbp$setFlowerCooldown(int ticks);

    @Invoker("isHiveValid")
    boolean vbp$isHiveValid();

    @Invoker("isTooFarAway")
    boolean vbp$isTooFarAway(BlockPos pos);

    @Invoker("closerThan")
    boolean vbp$closerThan(BlockPos pos, int distance);
}
