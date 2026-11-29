package com.coolfreeze23.vbparity.systems.core.mixin;

import com.blackgear.vanillabackport.common.level.entities.mob.animal.happy_ghast.TemptGoal;
import com.coolfreeze23.vbparity.systems.core.TemptRange;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/**
 * SYS-19: VB's own tempt goal (happy ghast 16, sulfur cube 8 through {@code setTemptRange}) reads the {@code tempt_range}
 * attribute instead, which carries the same native values and can be changed like natively.
 */
@Mixin(TemptGoal.class)
public abstract class VbTemptGoalRangeMixin {
    @Shadow
    @Final
    protected Mob mob;

    @WrapOperation(method = "canUse", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/ai/targeting/TargetingConditions;range(D)Lnet/minecraft/world/entity/ai/targeting/TargetingConditions;"))
    private TargetingConditions vbp$temptRange(TargetingConditions conditions, double range, Operation<TargetingConditions> original) {
        return original.call(conditions, TemptRange.of(this.mob, range));
    }
}
