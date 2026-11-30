package com.coolfreeze23.vbparity.rentity.mixin.mount;

import com.coolfreeze23.vbparity.rentity.MountEvents;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** RES-ENT-E03: A converted mob taking its old vehicle (1.21.1 Mob.convertTo) mounts silently, as the native caller passes sendEventAndTriggers = false. */
@Mixin(net.minecraft.world.entity.Mob.class)
public abstract class MobConvertMountMixin {
    @WrapOperation(method = "convertTo", at = @At(value = "INVOKE", target = "startRiding(Lnet/minecraft/world/entity/Entity;Z)Z"))
    private boolean vbp$silentMount0(net.minecraft.world.entity.Mob passenger, Entity vehicle, boolean force, Operation<Boolean> original) {
        return MountEvents.silently(() -> original.call(passenger, vehicle, force));
    }
}
