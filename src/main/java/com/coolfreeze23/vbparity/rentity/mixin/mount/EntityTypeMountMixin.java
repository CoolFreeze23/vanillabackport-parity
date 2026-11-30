package com.coolfreeze23.vbparity.rentity.mixin.mount;

import com.coolfreeze23.vbparity.rentity.MountEvents;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** RES-ENT-E03: Loading a passenger with its vehicle (EntityType.loadEntityRecursive) mounts silently, as the native caller passes sendEventAndTriggers = false. */
@Mixin(net.minecraft.world.entity.EntityType.class)
public abstract class EntityTypeMountMixin {
    @WrapOperation(method = "lambda$loadEntityRecursive$7", at = @At(value = "INVOKE", target = "startRiding(Lnet/minecraft/world/entity/Entity;Z)Z"))
    private static boolean vbp$silentMount0(Entity passenger, Entity vehicle, boolean force, Operation<Boolean> original) {
        return MountEvents.silently(() -> original.call(passenger, vehicle, force));
    }
}
