package com.coolfreeze23.vbparity.rentity.mixin.client;

import com.coolfreeze23.vbparity.rentity.client.VehicleOnGroundSender;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ServerboundMoveVehiclePacket;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** RES-ENT-E15: the steered vehicle's on-ground flag goes to the server right before each vehicle move packet. */
@Mixin(LocalPlayer.class)
public abstract class LocalPlayerVehicleOnGroundMixin {
    @WrapOperation(method = "tick", at = @At(value = "NEW", target = "(Lnet/minecraft/world/entity/Entity;)Lnet/minecraft/network/protocol/game/ServerboundMoveVehiclePacket;"))
    private ServerboundMoveVehiclePacket vbp$sendOnGround(Entity vehicle, Operation<ServerboundMoveVehiclePacket> original) {
        VehicleOnGroundSender.beforeVehicleMove(vehicle);
        return original.call(vehicle);
    }
}
