package com.coolfreeze23.vbparity.animals.bee.mixin;

import com.coolfreeze23.vbparity.animals.bee.FollowRanges;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** PAS-DS-02: a saved 1.21.1 default follow range loads as native 16 (and back with the switch off). */
@Mixin(LivingEntity.class)
public abstract class FollowRangeLoadMixin {
    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void vbp$convertFollowRange(CompoundTag tag, CallbackInfo ci) {
        FollowRanges.apply((LivingEntity) (Object) this);
    }
}
