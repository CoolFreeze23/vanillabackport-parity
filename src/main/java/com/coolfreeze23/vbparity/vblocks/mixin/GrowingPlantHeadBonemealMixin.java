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

/** Trace D-NEW-4: native GrowingPlantHeadBlock adds isInsideBuildHeight(growth position). */
@Mixin(GrowingPlantHeadBlock.class)
public abstract class GrowingPlantHeadBonemealMixin {
    @ModifyReturnValue(method = "isValidBonemealTarget", at = @At("RETURN"))
    private boolean vbp$nativeTarget(boolean valid, @Local(argsOnly = true) LevelReader level, @Local(argsOnly = true) BlockPos pos,
                                     @Local(argsOnly = true) BlockState state) {
        if (!ParityConfig.NATIVE_BONEMEAL_TARGETS.get()) {
            return valid;
        }
        return valid && !level.isOutsideBuildHeight(pos.relative(((GrowingPlantBlockAccessor) this).vbp$growthDirection()));
    }
}
