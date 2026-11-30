package com.coolfreeze23.vbparity.rentity.mixin.mount;

import com.coolfreeze23.vbparity.rentity.MountEvents;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** RES-ENT-E03: A player rejoining the vehicle they logged out on mounts silently, as the native caller passes sendEventAndTriggers = false. */
@Mixin(net.minecraft.server.players.PlayerList.class)
public abstract class PlayerListMountMixin {
    @WrapOperation(method = "placeNewPlayer", at = @At(value = "INVOKE", target = "startRiding(Lnet/minecraft/world/entity/Entity;Z)Z"))
    private boolean vbp$silentMount0(net.minecraft.server.level.ServerPlayer passenger, Entity vehicle, boolean force, Operation<Boolean> original) {
        return MountEvents.silently(() -> original.call(passenger, vehicle, force));
    }
}
