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

/** VBLK-G01: native TallGrassBlock: the grown double plant must survive here, the block above must be empty and inside the build height. */
@Mixin(TallGrassBlock.class)
public abstract class TallGrassBonemealMixin {
    @ModifyReturnValue(method = "isValidBonemealTarget", at = @At("RETURN"))
    private boolean vbp$nativeTarget(boolean valid, @Local(argsOnly = true) LevelReader level, @Local(argsOnly = true) BlockPos pos,
                                     @Local(argsOnly = true) BlockState state) {
        if (!ParityConfig.NATIVE_BONEMEAL_TARGETS.get()) {
            return valid;
        }
        BlockState grown = (state.is(Blocks.FERN) ? Blocks.LARGE_FERN : Blocks.TALL_GRASS).defaultBlockState();
        return grown.canSurvive(level, pos) && level.isEmptyBlock(pos.above()) && !level.isOutsideBuildHeight(pos.above());
    }
}
