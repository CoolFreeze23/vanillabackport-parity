package com.coolfreeze23.vbparity.vblocks.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Trace A-NEW-6 (native_block_update_order): native BedBlock.setPlacedBy only places the head
 * (setBlockAndUpdate); 1.21.1 then also sends blockUpdated(pos, AIR) and a shape update round from the foot.
 */
@Mixin(BedBlock.class)
public abstract class BedPlacementMixin {
    @WrapWithCondition(method = "setPlacedBy", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/Level;blockUpdated(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/Block;)V"))
    private boolean vbp$noBlockUpdated(Level level, BlockPos pos, Block block) {
        return !ParityConfig.NATIVE_BLOCK_UPDATE_ORDER.get();
    }

    @WrapWithCondition(method = "setPlacedBy", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/block/state/BlockState;updateNeighbourShapes(Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/core/BlockPos;I)V"))
    private boolean vbp$noShapeRound(BlockState state, LevelAccessor level, BlockPos pos, int flags) {
        return !ParityConfig.NATIVE_BLOCK_UPDATE_ORDER.get();
    }
}
