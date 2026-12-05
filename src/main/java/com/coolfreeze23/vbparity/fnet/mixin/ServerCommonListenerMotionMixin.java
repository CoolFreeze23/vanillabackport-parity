package com.coolfreeze23.vbparity.fnet.mixin;

import com.coolfreeze23.vbparity.fnet.EntityMotionSync;
import net.minecraft.network.PacketSendListener;
import net.minecraft.network.protocol.Packet;
import net.minecraft.server.network.ServerCommonPacketListenerImpl;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** FIN-SERVER-35: an entity motion or add-entity packet past the clamp is followed by the full velocity. */
@Mixin(ServerCommonPacketListenerImpl.class)
public abstract class ServerCommonListenerMotionMixin {
    @Inject(method = "send(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketSendListener;)V", at = @At("TAIL"))
    private void vbp$fullMotionFollowUp(Packet<?> packet, @Nullable PacketSendListener listener, CallbackInfo ci) {
        if ((Object) this instanceof ServerGamePacketListenerImpl game) {
            EntityMotionSync.afterSend(game, packet);
        }
    }
}
