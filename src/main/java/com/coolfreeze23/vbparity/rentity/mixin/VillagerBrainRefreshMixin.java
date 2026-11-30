package com.coolfreeze23.vbparity.rentity.mixin;

import com.coolfreeze23.vbparity.ai.mixin.BrainAccessor;
import com.coolfreeze23.vbparity.ai.mixin.SensorAccessor;
import com.coolfreeze23.vbparity.rentity.REntity;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.Map;
import java.util.Optional;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.memory.ExpirableValue;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.sensing.Sensor;
import net.minecraft.world.entity.npc.Villager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * RES-ENT-S02: native Villager.refreshBrain builds the new brain from oldBrain.pack(): only memories with a codec are
 * kept, and every sensor gets a fresh start delay from the villager's random (in sensor order). 1.21.1's
 * copyWithoutBehaviors kept every memory and drew the delays from the static sensor random.
 */
@Mixin(Villager.class)
public abstract class VillagerBrainRefreshMixin {
    @WrapOperation(method = "refreshBrain", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/ai/Brain;copyWithoutBehaviors()Lnet/minecraft/world/entity/ai/Brain;"))
    private Brain<?> vbp$nativeRefresh(Brain<?> old, Operation<Brain<?>> original) {
        Brain<?> brain = original.call(old);
        if (!REntity.on(ParityConfig.NATIVE_VILLAGER_BRAIN_REFRESH)) {
            return brain;
        }
        Villager self = (Villager) (Object) this;
        for (Sensor<?> sensor : ((BrainAccessor) brain).vbp$sensors().values()) {
            SensorAccessor access = (SensorAccessor) sensor;
            access.vbp$setTimeToTick(self.getRandom().nextInt(access.vbp$scanRate()));
        }
        for (Map.Entry<MemoryModuleType<?>, Optional<? extends ExpirableValue<?>>> entry : brain.getMemories().entrySet()) {
            if (entry.getValue().isPresent() && entry.getKey().getCodec().isEmpty()) {
                entry.setValue(Optional.empty());
            }
        }
        return brain;
    }
}
