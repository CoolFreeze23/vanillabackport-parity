package com.coolfreeze23.vbparity.vblocks.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.GrowingPlantBodyBlock;
import net.minecraft.world.level.block.GrowingPlantHeadBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Trace D-NEW-4: native GrowingPlantBodyBlock adds isInsideBuildHeight(head position + growth direction). */
@Mixin(GrowingPlantBodyBlock.class)
public abstract class GrowingPlantBodyBonemealMixin {
    @WrapOperation(
            method = "isValidBonemealTarget",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/GrowingPlantHeadBlock;canGrowInto(Lnet/minecraft/world/level/block/state/BlockState;)Z")
    )
    private boolean vbp$nativeTarget(GrowingPlantHeadBlock headBlock, BlockState aboveState, Operation<Boolean> original,
                                     @Local(argsOnly = true) LevelReader level, @Local Optional<BlockPos> head) {
        if (!original.call(headBlock, aboveState)) {
            return false;
        }
        if (!ParityConfig.NATIVE_BONEMEAL_TARGETS.get() || head.isEmpty()) {
            return true;
        }
        return !level.isOutsideBuildHeight(head.get().relative(((GrowingPlantBlockAccessor) this).vbp$growthDirection()));
    }
}
