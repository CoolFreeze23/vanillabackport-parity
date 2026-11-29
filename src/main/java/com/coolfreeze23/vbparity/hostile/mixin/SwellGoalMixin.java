package com.coolfreeze23.vbparity.hostile.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.SwellGoal;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/** HOS-C10: native SwellGoal neither starts nor keeps swelling at a target that is dead or dying. */
@Mixin(SwellGoal.class)
public abstract class SwellGoalMixin {
    @Unique
    private static LivingEntity vbp$alive(LivingEntity target) {
        return target != null && target.isDeadOrDying() && ParityConfig.NATIVE_SWELL_GOAL.get() ? null : target;
    }

    @ModifyExpressionValue(method = "canUse", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/monster/Creeper;getTarget()Lnet/minecraft/world/entity/LivingEntity;"))
    private LivingEntity vbp$canUseTarget(LivingEntity target) {
        return vbp$alive(target);
    }

    @ModifyExpressionValue(method = "tick", at = @At(value = "FIELD", opcode = Opcodes.GETFIELD, ordinal = 0,
        target = "Lnet/minecraft/world/entity/ai/goal/SwellGoal;target:Lnet/minecraft/world/entity/LivingEntity;"))
    private LivingEntity vbp$tickTarget(LivingEntity target) {
        return vbp$alive(target);
    }
}
