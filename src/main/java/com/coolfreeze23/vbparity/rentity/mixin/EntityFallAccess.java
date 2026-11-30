package com.coolfreeze23.vbparity.rentity.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Entity.class)
public interface EntityFallAccess {
    @Invoker("checkSupportingBlock")
    void vbp$checkSupportingBlock(boolean onGround, @Nullable Vec3 movement);

    @Invoker("checkFallDamage")
    void vbp$checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos);
}
