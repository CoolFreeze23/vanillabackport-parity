package com.coolfreeze23.vbparity.vblocks.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.Shadow;

/** Trace A-NEW-2: native BambooStalkBlock: the growth position pos.above(heightAbove + 1) must be inside the build height and empty. */
@Mixin(BambooStalkBlock.class)
public abstract class BambooStalkBonemealMixin {
    @Shadow
    protected abstract int getHeightAboveUpToMax(net.minecraft.world.level.BlockGetter level, BlockPos pos);

    @ModifyReturnValue(method = "isValidBonemealTarget", at = @At("RETURN"))
    private boolean vbp$nativeTarget(boolean valid, @Local(argsOnly = true) LevelReader level, @Local(argsOnly = true) BlockPos pos,
                                     @Local(argsOnly = true) BlockState state) {
        if (!ParityConfig.NATIVE_BONEMEAL_TARGETS.get()) {
            return valid;
        }
        BlockPos growthPos = pos.above(this.getHeightAboveUpToMax(level, pos) + 1);
        return valid && !level.isOutsideBuildHeight(growthPos) && level.isEmptyBlock(growthPos);
    }
}
