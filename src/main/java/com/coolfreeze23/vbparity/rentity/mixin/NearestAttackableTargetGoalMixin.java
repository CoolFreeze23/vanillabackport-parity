package com.coolfreeze23.vbparity.rentity.mixin;

import com.coolfreeze23.vbparity.rentity.REntity;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import org.objectweb.asm.Opcodes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.goal.target.TargetGoal;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * Native NearestAttackableTargetGoal:
 * <ul>
 * <li>RES-ENT-G02: getTargetSearchArea inflates the box by the follow distance on every axis (1.21.1: 4 vertically).</li>
 * <li>RES-ENT-G03: each search uses targetConditions.range(getFollowDistance()), the live follow range (1.21.1 keeps the
 * range the goal was built with, before any modifier). range() mutates the shared conditions, as natively.</li>
 * </ul>
 */
@Mixin(NearestAttackableTargetGoal.class)
public abstract class NearestAttackableTargetGoalMixin extends TargetGoal {
    protected NearestAttackableTargetGoalMixin(Mob mob, boolean mustSee) {
        super(mob, mustSee);
    }

    @ModifyArg(method = "getTargetSearchArea", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/AABB;inflate(DDD)Lnet/minecraft/world/phys/AABB;"), index = 1)
    private double vbp$cubeSearchArea(double y, @Local(argsOnly = true) double targetDistance) {
        return REntity.on(ParityConfig.NATIVE_TARGET_SEARCH_AREA) ? targetDistance : y;
    }

    @ModifyExpressionValue(method = "findTarget", at = @At(value = "FIELD",
        target = "Lnet/minecraft/world/entity/ai/goal/target/NearestAttackableTargetGoal;targetConditions:Lnet/minecraft/world/entity/ai/targeting/TargetingConditions;",
        opcode = Opcodes.GETFIELD))
    private TargetingConditions vbp$liveRange(TargetingConditions conditions) {
        return REntity.on(ParityConfig.NATIVE_TARGET_SEARCH_AREA) ? conditions.range(this.getFollowDistance()) : conditions;
    }
}
