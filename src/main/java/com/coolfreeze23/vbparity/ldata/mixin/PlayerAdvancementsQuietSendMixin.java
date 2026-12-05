package com.coolfreeze23.vbparity.ldata.mixin;

import com.coolfreeze23.vbparity.ldata.QuietAdvancements;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.game.ClientboundUpdateAdvancementsPacket;
import net.minecraft.server.PlayerAdvancements;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** DATA-A02: during a quiet flush ({@link QuietAdvancements#flushQuietly}) the update packet goes out as the quiet payload. */
@Mixin(PlayerAdvancements.class)
public abstract class PlayerAdvancementsQuietSendMixin {
    @WrapOperation(method = "flushDirty(Lnet/minecraft/server/level/ServerPlayer;)V", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/server/network/ServerGamePacketListenerImpl;send(Lnet/minecraft/network/protocol/Packet;)V"))
    private void vbp$sendQuietly(ServerGamePacketListenerImpl connection, Packet<?> packet, Operation<Void> original) {
        if (QuietAdvancements.SENDING.get() && packet instanceof ClientboundUpdateAdvancementsPacket update) {
            original.call(connection, new ClientboundCustomPayloadPacket(new QuietAdvancements.Payload(update)));
        } else {
            original.call(connection, packet);
        }
    }
}
