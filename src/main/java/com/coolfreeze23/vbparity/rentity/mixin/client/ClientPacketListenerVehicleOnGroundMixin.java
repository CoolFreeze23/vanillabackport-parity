package com.coolfreeze23.vbparity.rentity.mixin.client;

import com.coolfreeze23.vbparity.rentity.client.VehicleOnGroundSender;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ServerboundMoveVehiclePacket;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** RES-ENT-E15: the vehicle move echoed after a server correction carries the on-ground flag too. */
@Mixin(ClientPacketListener.class)
public abstract class ClientPacketListenerVehicleOnGroundMixin {
    @WrapOperation(method = "handleMoveVehicle", at = @At(value = "NEW", target = "(Lnet/minecraft/world/entity/Entity;)Lnet/minecraft/network/protocol/game/ServerboundMoveVehiclePacket;"))
    private ServerboundMoveVehiclePacket vbp$sendOnGround(Entity vehicle, Operation<ServerboundMoveVehiclePacket> original) {
        VehicleOnGroundSender.beforeVehicleMove(vehicle);
        return original.call(vehicle);
    }
}
