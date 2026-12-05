package com.coolfreeze23.vbparity.rem.mixin;

import com.coolfreeze23.vbparity.rem.particle.DragonBreathPowers;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.network.protocol.Packet;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** FIN-SERVER-16: a particle packet with a dragon breath power goes to clients with this add-on as its power payload. */
@Mixin(ServerLevel.class)
public abstract class ServerLevelParticlePowerMixin {
    @WrapOperation(method = "sendParticles(Lnet/minecraft/server/level/ServerPlayer;ZDDDLnet/minecraft/network/protocol/Packet;)Z",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/server/network/ServerGamePacketListenerImpl;send(Lnet/minecraft/network/protocol/Packet;)V"))
    private void vbp$powerPayload(ServerGamePacketListenerImpl connection, Packet<?> packet, Operation<Void> original) {
        DragonBreathPowers.send(connection.player, packet, p -> original.call(connection, p));
    }
}
