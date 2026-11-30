package com.coolfreeze23.vbparity.rentity.mixin;

import com.coolfreeze23.vbparity.rentity.REntity;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.level.pathfinder.PathfindingContext;
import net.minecraft.world.level.pathfinder.SwimNodeEvaluator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * RES-ENT-N06: native SwimNodeEvaluator.getPathTypeOfMob tests the block below an air cell for
 * isPathfindable(WATER), so an air cell just above water is BREACH. 1.21.1 tests the air itself (never pathfindable
 * for water), so dolphins never planned breaching nodes.
 */
@Mixin(SwimNodeEvaluator.class)
public abstract class SwimNodeEvaluatorBreachMixin {
    @WrapOperation(method = "getPathTypeOfMob", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/block/state/BlockState;isPathfindable(Lnet/minecraft/world/level/pathfinder/PathComputationType;)Z", ordinal = 0))
    private boolean vbp$belowState(BlockState state, PathComputationType type, Operation<Boolean> original,
        @Local(argsOnly = true) PathfindingContext context, @Local BlockPos.MutableBlockPos pos) {
        if (REntity.on(ParityConfig.NATIVE_SWIM_PATHS)) {
            return original.call(context.getBlockState(pos.below()), type);
        }
        return original.call(state, type);
    }
}
