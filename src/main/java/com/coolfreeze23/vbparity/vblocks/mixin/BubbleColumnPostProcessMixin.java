package com.coolfreeze23.vbparity.vblocks.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BubbleColumnBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * VBLK-P11: native MAGMA_BLOCK and SOUL_SAND post-process the water above them (Blocks::postProcessAbove), and the
 * water's tick forms the bubble column during chunk post-processing. 1.21.1 only schedules a 20-tick check for magma
 * (none for soul sand). With soul sand marked for post-processing (BlockStatePropertiesMixin), the column is formed
 * as soon as the generated magma or soul sand is post-processed.
 */
@Mixin(LevelChunk.class)
public abstract class BubbleColumnPostProcessMixin {
    @WrapOperation(method = "postProcessGeneration", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/Level;setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;I)Z"))
    private boolean vbp$formColumn(Level level, BlockPos pos, BlockState state, int flags, Operation<Boolean> original) {
        boolean result = original.call(level, pos, state, flags);
        if ((state.is(Blocks.MAGMA_BLOCK) || state.is(Blocks.SOUL_SAND)) && ParityConfig.NATIVE_BUBBLE_COLUMN_POSTPROCESS.get()) {
            BubbleColumnBlock.updateColumn(level, pos.above(), state);
        }
        return result;
    }
}
