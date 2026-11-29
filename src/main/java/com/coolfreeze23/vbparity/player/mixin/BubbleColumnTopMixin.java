package com.coolfreeze23.vbparity.player.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BubbleColumnBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * VP-MV11: the top of a bubble column gives the strong above-column push when the block above has no collision and no
 * fluid (a sign, torch, open trapdoor...), as in the current game (1.21.1: only air). The current game asks the block
 * above for its collision shape at the column's own position; that is kept.
 */
@Mixin(BubbleColumnBlock.class)
public abstract class BubbleColumnTopMixin {
    @WrapOperation(method = "entityInside", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;isAir()Z"))
    private boolean vbp$nothingAbove(BlockState above, Operation<Boolean> original, @Local(argsOnly = true) Level level, @Local(argsOnly = true) BlockPos pos) {
        if (!ParityConfig.NATIVE_BUBBLE_COLUMNS.get()) {
            return original.call(above);
        }
        return above.getCollisionShape(level, pos).isEmpty() && above.getFluidState().isEmpty();
    }
}
