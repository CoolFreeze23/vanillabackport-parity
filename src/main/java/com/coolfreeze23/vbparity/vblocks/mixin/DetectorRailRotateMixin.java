package com.coolfreeze23.vbparity.vblocks.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.world.level.block.DetectorRailBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.RailShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Trace M-NEW-7 (native_rails): native BaseRailBlock.rotate keeps NORTH_SOUTH and EAST_WEST on a 180 degree rotation;
 * 1.21.1 DetectorRailBlock falls through into the counter-clockwise case and turns them sideways.
 */
@Mixin(DetectorRailBlock.class)
public abstract class DetectorRailRotateMixin {
    @Inject(method = "rotate", at = @At("HEAD"), cancellable = true)
    private void vbp$straightStays(BlockState state, Rotation rotation, CallbackInfoReturnable<BlockState> cir) {
        if (rotation == Rotation.CLOCKWISE_180 && ParityConfig.NATIVE_RAILS.get()) {
            RailShape shape = state.getValue(DetectorRailBlock.SHAPE);
            if (shape == RailShape.NORTH_SOUTH || shape == RailShape.EAST_WEST) {
                cir.setReturnValue(state);
            }
        }
    }
}
