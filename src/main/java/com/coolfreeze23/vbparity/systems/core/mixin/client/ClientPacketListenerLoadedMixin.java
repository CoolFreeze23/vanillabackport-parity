package com.coolfreeze23.vbparity.systems.core.mixin.client;

import com.coolfreeze23.vbparity.systems.core.ClientLoaded;
import net.minecraft.client.gui.screens.ReceivingLevelScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.LevelLoadStatusManager;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * SYS-13 (a), client half: like the current game's {@code ClientPacketListener.notifyPlayerLoaded}, once the level-loading
 * screen's level is ready after a login or respawn, tell the server (if it has this mod) that the client has loaded.
 */
@Mixin(ClientPacketListener.class)
public abstract class ClientPacketListenerLoadedMixin {
    @Shadow
    private LevelLoadStatusManager levelLoadStatusManager;

    @Unique
    private boolean vbp$clientLoaded;

    @Inject(method = "startWaitingForNewLevel(Lnet/minecraft/client/player/LocalPlayer;Lnet/minecraft/client/multiplayer/ClientLevel;Lnet/minecraft/client/gui/screens/ReceivingLevelScreen$Reason;Lnet/minecraft/resources/ResourceKey;Lnet/minecraft/resources/ResourceKey;)V",
        at = @At("HEAD"))
    private void vbp$notLoaded(LocalPlayer player, ClientLevel level, ReceivingLevelScreen.Reason reason, ResourceKey<Level> to, ResourceKey<Level> from, CallbackInfo ci) {
        this.vbp$clientLoaded = false;
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void vbp$notifyPlayerLoaded(CallbackInfo ci) {
        if (!this.vbp$clientLoaded && this.levelLoadStatusManager != null && this.levelLoadStatusManager.levelReady()) {
            this.vbp$clientLoaded = true;
            ClientPacketListener self = (ClientPacketListener) (Object) this;
            if (self.hasChannel(ClientLoaded.PlayerLoadedPayload.TYPE)) {
                self.send(ClientLoaded.PlayerLoadedPayload.INSTANCE);
            }
        }
    }
}
