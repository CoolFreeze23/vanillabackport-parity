package com.coolfreeze23.vbparity.vblocks.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.GrowingPlantHeadBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Trace D-NEW-4: native GrowingPlantHeadBlock.performBonemeal stops growing at the build limit. */
@Mixin(GrowingPlantHeadBlock.class)
public abstract class GrowingPlantHeadGrowthMixin {
    @ModifyExpressionValue(method = "performBonemeal", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/block/GrowingPlantHeadBlock;canGrowInto(Lnet/minecraft/world/level/block/state/BlockState;)Z"))
    private boolean vbp$insideBuildHeight(boolean canGrow, @Local(argsOnly = true) ServerLevel level, @Local(ordinal = 1) BlockPos growthPos) {
        return canGrow && (!ParityConfig.NATIVE_BONEMEAL_TARGETS.get() || !level.isOutsideBuildHeight(growthPos));
    }
}
