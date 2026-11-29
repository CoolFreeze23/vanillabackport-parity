package com.coolfreeze23.vbparity.vblocks.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.PointedDripstoneBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Trace N-NEW-5: native PointedDripstoneBlock.canGrow tests the fluid two above the stalactite (source water in any
 * block, waterlogged blocks too); 1.21.1 needs a water block.
 */
@Mixin(PointedDripstoneBlock.class)
public abstract class DripstoneGrowthMixin {
    @Inject(method = "canGrow(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/block/state/BlockState;)Z",
        at = @At("HEAD"), cancellable = true)
    private static void vbp$anySourceWater(BlockState dripstoneState, BlockState state, CallbackInfoReturnable<Boolean> cir) {
        if (ParityConfig.NATIVE_DRIPSTONE_GROWTH.get()) {
            FluidState fluid = state.getFluidState();
            cir.setReturnValue(dripstoneState.is(Blocks.DRIPSTONE_BLOCK) && fluid.is(Fluids.WATER) && fluid.isSource());
        }
    }
}
