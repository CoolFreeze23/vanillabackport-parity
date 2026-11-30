package com.coolfreeze23.vbparity.rdata.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.UnderwaterMagmaFeature;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * DATA-F03: native {@code UnderwaterMagmaFeature.isValidPlacement}: the block must not be water or air, and the block
 * below and the four horizontal neighbours must each show a full occluding face towards it. 1.21.1 only refused water
 * and air neighbours, so magma also formed next to lava, plants, slabs and other non-full blocks.
 */
@Mixin(UnderwaterMagmaFeature.class)
public abstract class UnderwaterMagmaMixin {
    @Inject(method = "isValidPlacement", at = @At("HEAD"), cancellable = true)
    private void vbp$native(WorldGenLevel level, BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        if (!ParityConfig.on(ParityConfig.NATIVE_UNDERWATER_MAGMA)) {
            return;
        }
        BlockState state = level.getBlockState(pos);
        if (state.is(Blocks.WATER) || state.isAir() || vbp$visibleFromOutside(level, pos.below(), Direction.UP)) {
            cir.setReturnValue(false);
            return;
        }
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            if (vbp$visibleFromOutside(level, pos.relative(direction), direction.getOpposite())) {
                cir.setReturnValue(false);
                return;
            }
        }
        cir.setReturnValue(true);
    }

    @Unique
    private static boolean vbp$visibleFromOutside(WorldGenLevel level, BlockPos pos, Direction coveredDirection) {
        VoxelShape face = level.getBlockState(pos).getFaceOcclusionShape(level, pos, coveredDirection);
        return face == Shapes.empty() || !Block.isShapeFullBlock(face);
    }
}
