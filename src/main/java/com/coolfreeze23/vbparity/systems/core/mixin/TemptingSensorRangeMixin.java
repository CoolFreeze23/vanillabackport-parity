package com.coolfreeze23.vbparity.systems.core.mixin;

import com.coolfreeze23.vbparity.systems.core.TemptRange;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.sensing.TemptingSensor;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * SYS-19: native {@code TemptingSensor.doTick}: the targeting range is the mob's {@code tempt_range} attribute
 * ({@code TEMPT_TARGETING.copy().range(tempt_range)}), with no separate fixed 10-block distance filter. Mobs without the
 * attribute keep the 1.21.1 sensor. Only the two filter lambdas change, so other mixins on {@code doTick} still apply.
 */
@Mixin(TemptingSensor.class)
public abstract class TemptingSensorRangeMixin {
    @Unique
    private static final TargetingConditions VBP$TEMPT_TARGETING = TargetingConditions.forNonCombat().ignoreLineOfSight();

    @WrapOperation(method = "lambda$doTick$0", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/ai/targeting/TargetingConditions;test(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/entity/LivingEntity;)Z"))
    private static boolean vbp$nativeTemptTargeting(TargetingConditions conditions, LivingEntity body, LivingEntity player, Operation<Boolean> original) {
        if (body != null && TemptRange.has(body)) {
            return VBP$TEMPT_TARGETING.copy().range((float) TemptRange.of(body, 10.0)).test(body, player);
        }
        return original.call(conditions, body, player);
    }

    @ModifyExpressionValue(method = "lambda$doTick$1", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/PathfinderMob;closerThan(Lnet/minecraft/world/entity/Entity;D)Z"))
    private static boolean vbp$noFixedDistance(boolean closer, @Local(argsOnly = true) PathfinderMob body) {
        return closer || TemptRange.has(body);
    }
}
