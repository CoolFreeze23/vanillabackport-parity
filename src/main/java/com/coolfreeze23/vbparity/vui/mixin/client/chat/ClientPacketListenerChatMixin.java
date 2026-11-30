package com.coolfreeze23.vbparity.vui.mixin.client.chat;

import com.coolfreeze23.vbparity.vui.chat.ChatDrafts;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.ReceivingLevelScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Native ClientPacketListener.startClientLoad: an open chat screen is kept (preserveCurrentChatScreen) for after loading. */
@Mixin(ClientPacketListener.class)
public abstract class ClientPacketListenerChatMixin {
    @Inject(method = "startWaitingForNewLevel(Lnet/minecraft/client/player/LocalPlayer;Lnet/minecraft/client/multiplayer/ClientLevel;Lnet/minecraft/client/gui/screens/ReceivingLevelScreen$Reason;Lnet/minecraft/resources/ResourceKey;Lnet/minecraft/resources/ResourceKey;)V",
        at = @At("HEAD"))
    private void vbp$preserveChat(LocalPlayer player, ClientLevel level, ReceivingLevelScreen.Reason reason,
                                  @Nullable ResourceKey<Level> to, @Nullable ResourceKey<Level> from, CallbackInfo ci) {
        if (ChatDrafts.on() && Minecraft.getInstance().screen instanceof ChatScreen chat) {
            ChatDrafts.preserve(chat);
        }
    }
}
