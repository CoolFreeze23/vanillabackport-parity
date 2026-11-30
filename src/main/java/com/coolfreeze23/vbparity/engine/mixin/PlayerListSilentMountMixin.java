package com.coolfreeze23.vbparity.engine.mixin;

import com.coolfreeze23.vbparity.engine.NativeRiding;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.Entity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** ENG-D01: a player logging in on a vehicle mounts silently (native ServerPlayer.loadAndSpawnParentVehicle). */
@Mixin(PlayerList.class)
public abstract class PlayerListSilentMountMixin {
    @WrapOperation(method = "placeNewPlayer", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerPlayer;startRiding(Lnet/minecraft/world/entity/Entity;Z)Z"))
    private boolean vbp$silentMount(ServerPlayer rider, Entity vehicle, boolean force, Operation<Boolean> original) {
        return NativeRiding.silently(() -> original.call(rider, vehicle, force));
    }
}
