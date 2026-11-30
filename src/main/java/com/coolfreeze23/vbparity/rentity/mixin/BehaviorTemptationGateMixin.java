package com.coolfreeze23.vbparity.rentity.mixin;

import com.coolfreeze23.vbparity.rentity.REntity;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.behavior.Behavior;
import net.minecraft.world.entity.ai.behavior.FollowTemptation;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** RES-ENT-B03: native FollowTemptation's entry condition IS_TEMPTED VALUE_ABSENT (1.21.1: REGISTERED). */
@Mixin(Behavior.class)
public abstract class BehaviorTemptationGateMixin {
    @ModifyExpressionValue(method = "tryStart", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/ai/behavior/Behavior;checkExtraStartConditions(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/LivingEntity;)Z"))
    private boolean vbp$notWhileTempted(boolean canStart, @Local(argsOnly = true) LivingEntity owner) {
        return canStart && !((Object) this instanceof FollowTemptation && REntity.on(ParityConfig.NATIVE_TEMPTATION_MEMORY)
            && owner.getBrain().hasMemoryValue(MemoryModuleType.IS_TEMPTED));
    }
}
