package com.coolfreeze23.vbparity.animals.bee.mixin;

import com.coolfreeze23.vbparity.animals.bee.BeeForaging;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * PAS-FA-05: natively a bee grows cave vines only when bone meal would work, and the grown state then goes through the
 * normal path (particles, setBlock, crop counter), so glow berries count toward the 10-crop cap.
 */
@Mixin(targets = "net.minecraft.world.entity.animal.Bee$BeeGrowCropGoal")
public abstract class BeeGrowCropGoalMixin {
    @WrapOperation(
        method = "tick",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/BonemealableBlock;performBonemeal(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/util/RandomSource;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)V")
    )
    private void vbp$caveVines(BonemealableBlock block, ServerLevel level, RandomSource random, BlockPos pos, BlockState state,
                               Operation<Void> original, @Local(ordinal = 1) LocalRef<BlockState> growState) {
        if (!BeeForaging.on()) {
            original.call(block, level, random, pos, state);
            return;
        }
        if (block.isValidBonemealTarget(level, pos, state)) {
            original.call(block, level, random, pos, state);
            growState.set(level.getBlockState(pos));
        }
    }
}
