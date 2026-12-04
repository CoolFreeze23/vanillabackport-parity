package com.coolfreeze23.vbparity.rentity.mixin;

import com.coolfreeze23.vbparity.rentity.REntity;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.behavior.RandomStroll;
import net.minecraft.world.entity.ai.util.GoalUtils;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * RES-ENT-B02: native RandomStroll.getTargetSwimPos stops the tier walk at the first point outside the mob's home
 * restriction (GoalUtils.mobRestricted for the tier's distance, then isWithinHome(Vec3)) and keeps the last good point.
 */
@Mixin(RandomStroll.class)
public abstract class RandomStrollSwimRestrictionMixin {
    @WrapOperation(method = "getTargetSwimPos", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/material/FluidState;isEmpty()Z"))
    private static boolean vbp$outsideRestriction(FluidState fluid, Operation<Boolean> original, @Local(argsOnly = true) PathfinderMob mob,
                                                  @Local int[][] tiers, @Local(ordinal = 1) int tierIndex, @Local(ordinal = 1) Vec3 target) {
        if (original.call(fluid)) {
            return true;
        }
        if (!REntity.on(ParityConfig.NATIVE_SWIM_STROLL_RESTRICTION) || !GoalUtils.mobRestricted(mob, tiers[tierIndex][0])) {
            return false;
        }
        // native Mob.isWithinHome(Vec3)
        float radius = mob.getRestrictRadius();
        BlockPos center = mob.getRestrictCenter();
        return !(radius == -1.0F || center.distToCenterSqr(target) < (double) (radius * radius));
    }
}
