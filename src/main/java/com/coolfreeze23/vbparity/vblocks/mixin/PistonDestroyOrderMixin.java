package com.coolfreeze23.vbparity.vblocks.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.vblocks.PistonDestroyOrder;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** VBLK-R01: see {@link PistonDestroyOrder}. */
@Mixin(PistonBaseBlock.class)
public abstract class PistonDestroyOrderMixin {
    @Inject(method = "moveBlocks", at = @At("HEAD"))
    private void vbp$begin(Level level, BlockPos pos, Direction facing, boolean extending, CallbackInfoReturnable<Boolean> cir) {
        if (ParityConfig.NATIVE_PISTON_DESTROY_ORDER.get() && !level.isClientSide) {
            PistonDestroyOrder.CURRENT.set(new PistonDestroyOrder.Context(level, PistonDestroyOrder.CURRENT.get()));
        }
    }

    @Inject(method = "moveBlocks", at = @At("RETURN"))
    private void vbp$end(Level level, BlockPos pos, Direction facing, boolean extending, CallbackInfoReturnable<Boolean> cir) {
        PistonDestroyOrder.Context context = PistonDestroyOrder.CURRENT.get();
        if (context != null && context.level == level) {
            PistonDestroyOrder.CURRENT.set(context.outer);
        }
    }

    @WrapOperation(method = "moveBlocks", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/block/state/BlockState;onDestroyedByPushReaction(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;Lnet/minecraft/world/level/material/FluidState;)V"))
    private void vbp$deferRemoval(BlockState state, Level level, BlockPos pos, Direction direction, FluidState fluid, Operation<Void> original) {
        PistonDestroyOrder.Context context = PistonDestroyOrder.CURRENT.get();
        if (context == null || context.level != level) {
            original.call(state, level, pos, direction, fluid);
            return;
        }
        context.suppressPos = pos.immutable();
        try {
            original.call(state, level, pos, direction, fluid);
        } finally {
            context.suppressPos = null;
        }
    }

    @WrapOperation(method = "moveBlocks", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/block/state/BlockState;updateIndirectNeighbourShapes(Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/core/BlockPos;I)V",
        ordinal = 2))
    private void vbp$replayRemoval(BlockState state, LevelAccessor level, BlockPos pos, int flags, Operation<Void> original) {
        PistonDestroyOrder.Context context = PistonDestroyOrder.CURRENT.get();
        if (context != null && context.level == level) {
            BlockState removed = context.deferred.remove(pos);
            if (removed != null) {
                context.replayPos = pos;
                try {
                    removed.onRemove(context.level, pos, Blocks.AIR.defaultBlockState(), false);
                } finally {
                    context.replayPos = null;
                }
            }
        }
        original.call(state, level, pos, flags);
    }
}
