package com.coolfreeze23.vbparity.fnet.mixin.client;

import com.coolfreeze23.vbparity.fnet.client.ChatRestrictions;
import com.coolfreeze23.vbparity.fnet.client.PredictionTeleport;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.chat.ChatListener;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * FIN-CLIENTUI-06: system chat from the server is a server line (native {@code GuiMessageSource.SYSTEM_SERVER}).
 * FIN-CLIENTUI-01: a server teleport marks the block-prediction sequence (native {@code onTeleport}).
 */
@Mixin(ClientPacketListener.class)
public abstract class ClientPacketListenerFnetMixin {
    @WrapOperation(method = "handleSystemChat", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/multiplayer/chat/ChatListener;handleSystemMessage(Lnet/minecraft/network/chat/Component;Z)V"))
    private void vbp$serverLine(ChatListener listener, Component message, boolean overlay, Operation<Void> original) {
        ChatRestrictions.runWithSource(ChatRestrictions.SYSTEM_SERVER, () -> original.call(listener, message, overlay));
    }

    @Inject(method = "handleMovePlayer", at = @At("TAIL"))
    private void vbp$markTeleport(ClientboundPlayerPositionPacket packet, CallbackInfo ci) {
        Minecraft minecraft = Minecraft.getInstance();
        if (PredictionTeleport.on() && minecraft.level != null) {
            ((PredictionTeleport.Handler) ((ClientLevelPredictionAccessor) minecraft.level).vbp$predictionHandler()).vbp$onTeleport();
        }
    }
}
