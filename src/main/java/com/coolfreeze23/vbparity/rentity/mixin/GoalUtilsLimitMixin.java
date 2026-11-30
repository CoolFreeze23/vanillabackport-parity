package com.coolfreeze23.vbparity.rentity.mixin;

import com.coolfreeze23.vbparity.rentity.REntity;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.util.GoalUtils;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** RES-ENT-G06: native GoalUtils.isOutsideLimits uses level.isOutsideBuildHeight (y above max Y is outside). */
@Mixin(GoalUtils.class)
public abstract class GoalUtilsLimitMixin {
    @ModifyReturnValue(method = "isOutsideLimits", at = @At("RETURN"))
    private static boolean vbp$buildHeight(boolean outside, BlockPos pos, PathfinderMob mob) {
        return outside || REntity.on(ParityConfig.NATIVE_HOME_BIAS) && mob.level().isOutsideBuildHeight(pos.getY());
    }
}
