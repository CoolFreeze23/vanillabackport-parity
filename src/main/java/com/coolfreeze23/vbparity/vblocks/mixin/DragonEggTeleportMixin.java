package com.coolfreeze23.vbparity.vblocks.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DragonEggBlock;
import net.minecraft.world.level.border.WorldBorder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Trace D-NEW-1: native DragonEggBlock.teleport only accepts an air target with a non-air block below it, inside
 * the world border and the build height (1.21.1 can teleport into mid-air, or outside the build height where the
 * egg is deleted). The draws are unchanged.
 */
@Mixin(DragonEggBlock.class)
public abstract class DragonEggTeleportMixin {
    @WrapOperation(method = "teleport", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/border/WorldBorder;isWithinBounds(Lnet/minecraft/core/BlockPos;)Z"))
    private boolean vbp$nativeTarget(WorldBorder border, BlockPos target, Operation<Boolean> original, @Local(argsOnly = true) Level level) {
        if (!ParityConfig.NATIVE_DRAGON_EGG.get()) {
            return original.call(border, target);
        }
        return !level.getBlockState(target.below()).isAir() && original.call(border, target) && !level.isOutsideBuildHeight(target);
    }
}
