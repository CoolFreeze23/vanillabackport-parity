package com.coolfreeze23.vbparity.vblocks.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.GrowingPlantHeadBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Trace D-NEW-8 (native_block_details): native GrowingPlantHeadBlock.updateShape, on an update from the support
 * side, turns a surviving head into body when its own plant already continues in the growth direction.
 */
@Mixin(GrowingPlantHeadBlock.class)
public abstract class GrowingPlantHeadShapeMixin {
    @Shadow
    protected abstract BlockState updateBodyAfterConvertedFromHead(BlockState head, BlockState body);

    @Inject(method = "updateShape", at = @At("HEAD"), cancellable = true)
    private void vbp$convertOnSupportUpdate(BlockState state, Direction facing, BlockState facingState, LevelAccessor level, BlockPos pos, BlockPos facingPos,
                                            CallbackInfoReturnable<BlockState> cir) {
        if (!ParityConfig.NATIVE_BLOCK_DETAILS.get()) {
            return;
        }
        Direction growth = ((GrowingPlantBlockAccessor) this).vbp$growthDirection();
        if (facing == growth.getOpposite() && state.canSurvive(level, pos)) {
            BlockState next = level.getBlockState(pos.relative(growth));
            if (next.is((Block) (Object) this) || next.is(((GrowingPlantBlockAccessor) this).vbp$getBodyBlock())) {
                cir.setReturnValue(this.updateBodyAfterConvertedFromHead(state, ((GrowingPlantBlockAccessor) this).vbp$getBodyBlock().defaultBlockState()));
            }
        }
    }
}
