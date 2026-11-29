package com.coolfreeze23.vbparity.vblocks.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.FlowingFluid;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * Trace S-NEW-1 (native_block_update_order): native FlowingFluid.tick sets a changed fluid level with flag 3 (neighbour
 * updates, then shape updates, then its tick is scheduled); 1.21.1 uses flag 2 (shape updates) and sends the
 * neighbour updates after scheduling.
 */
@Mixin(FlowingFluid.class)
public abstract class FlowingFluidUpdateMixin {
    @ModifyArg(method = "tick(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/material/FluidState;)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;I)Z",
            ordinal = 1), index = 2)
    private int vbp$flag3(int flags) {
        return ParityConfig.NATIVE_BLOCK_UPDATE_ORDER.get() ? 3 : flags;
    }

    @WrapWithCondition(method = "tick(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/material/FluidState;)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;updateNeighborsAt(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/Block;)V"))
    private boolean vbp$noLateUpdate(Level level, BlockPos pos, Block block) {
        return !ParityConfig.NATIVE_BLOCK_UPDATE_ORDER.get();
    }
}
