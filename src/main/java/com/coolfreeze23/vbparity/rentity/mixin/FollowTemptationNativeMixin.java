package com.coolfreeze23.vbparity.rentity.mixin;

import com.coolfreeze23.vbparity.rentity.REntity;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.Map;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.behavior.Behavior;
import net.minecraft.world.entity.ai.behavior.FollowTemptation;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * RES-ENT-B03: native FollowTemptation erases IS_TEMPTED when it stops (1.21.1 stores false, which is saved) and only
 * starts while IS_TEMPTED is absent (native entry condition VALUE_ABSENT, BehaviorTemptationGateMixin). Saved false values from 1.21.1 are erased on
 * load (LivingEntityTemptationLoadMixin), so only a mob saved mid-temptation is held back, as natively.
 */
@Mixin(FollowTemptation.class)
public abstract class FollowTemptationNativeMixin {
    @WrapOperation(method = "stop(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/PathfinderMob;J)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/ai/Brain;setMemory(Lnet/minecraft/world/entity/ai/memory/MemoryModuleType;Ljava/lang/Object;)V", ordinal = 1))
    private void vbp$eraseTempted(Brain<?> brain, MemoryModuleType<?> type, Object value, Operation<Void> original) {
        if (type == MemoryModuleType.IS_TEMPTED && REntity.on(ParityConfig.NATIVE_TEMPTATION_MEMORY)) {
            brain.eraseMemory(MemoryModuleType.IS_TEMPTED);
        } else {
            original.call(brain, type, value);
        }
    }
}
