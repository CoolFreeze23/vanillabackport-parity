package com.coolfreeze23.vbparity.vblocks.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.world.level.block.AzaleaBlock;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathComputationType;
import org.spongepowered.asm.mixin.Mixin;

/** VBLK-P08: native AzaleaBlock.isPathfindable returns false (mobs path around azalea and flowering azalea). */
@Mixin(AzaleaBlock.class)
public abstract class AzaleaPathfindingMixin extends BushBlock {
    protected AzaleaPathfindingMixin(Properties properties) {
        super(properties);
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return ParityConfig.NATIVE_AZALEA_PATHFINDING.get() ? false : super.isPathfindable(state, type);
    }
}
