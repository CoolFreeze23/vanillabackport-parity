package com.coolfreeze23.vbparity.rentity.client;

import com.coolfreeze23.vbparity.rentity.VehicleAuthority;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.network.PacketDistributor;

/** RES-ENT-E15 (client): the on-ground flag of the native ServerboundMoveVehiclePacket, sent just before the 1.21.1 packet. */
public final class VehicleOnGroundSender {
    private VehicleOnGroundSender() {
    }

    public static void beforeVehicleMove(Entity vehicle) {
        ClientPacketListener connection = Minecraft.getInstance().getConnection();
        if (connection != null && connection.hasChannel(VehicleAuthority.VehicleOnGroundPayload.TYPE)) {
            PacketDistributor.sendToServer(new VehicleAuthority.VehicleOnGroundPayload(vehicle.onGround()));
        }
    }
}
