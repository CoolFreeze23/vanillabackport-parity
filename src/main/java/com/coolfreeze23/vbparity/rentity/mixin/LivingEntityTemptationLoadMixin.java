package com.coolfreeze23.vbparity.rentity.mixin;

import com.coolfreeze23.vbparity.rentity.REntity;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** RES-ENT-B03 migration: an is_tempted:false saved by 1.21.1 is erased on load (natively the memory is absent). */
@Mixin(LivingEntity.class)
public abstract class LivingEntityTemptationLoadMixin {
    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void vbp$eraseSavedFalse(CompoundTag tag, CallbackInfo ci) {
        Brain<?> brain = ((LivingEntity) (Object) this).getBrain();
        if (brain != null && brain.checkMemory(MemoryModuleType.IS_TEMPTED, MemoryStatus.VALUE_PRESENT)
            && !brain.getMemory(MemoryModuleType.IS_TEMPTED).orElse(true) && REntity.on(ParityConfig.NATIVE_TEMPTATION_MEMORY)) {
            brain.eraseMemory(MemoryModuleType.IS_TEMPTED);
        }
    }
}
