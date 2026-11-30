package com.coolfreeze23.vbparity.vui.mixin.sound;

import com.coolfreeze23.vbparity.vui.sound.UiSounds;
import net.minecraft.network.protocol.Packet;
import net.minecraft.server.network.ServerCommonPacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * A client without this add-on has no SoundSource for the UI ordinal and would fail to read the packet: positioned
 * and stop-sound packets in the UI category (/playsound ... ui, /stopsound ... ui) go to it as MASTER, the category
 * 1.21.1 plays interface sounds in.
 */
@Mixin(ServerCommonPacketListenerImpl.class)
public abstract class ServerSoundPacketUiMixin {
    @ModifyVariable(method = "send(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketSendListener;)V", at = @At("HEAD"), argsOnly = true)
    private Packet<?> vbp$uiForVanilla(Packet<?> packet) {
        return UiSounds.forReceiver(packet, () -> ((ServerCommonPacketListenerImpl) (Object) this).hasChannel(UiSounds.Marker.TYPE));
    }
}
