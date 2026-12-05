package com.coolfreeze23.vbparity.lclient.mixin.client;

import com.coolfreeze23.vbparity.lclient.lan.LanServer;
import com.coolfreeze23.vbparity.lclient.lan.NativeLan;
import com.google.common.base.MoreObjects;
import com.google.common.collect.Lists;
import com.mojang.logging.LogUtils;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.client.server.LanServerPinger;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Native 26.2 IntegratedServer multiplayer state on the 1.21.1 integrated server (switch native_multiplayer_options).
 * The 1.21.1 {@code publishedGameType} field is native's {@code gameTypeForOtherPlayers}: it survives closing the world
 * and a default-game-mode change (1.21.1 cleared it there), and it is applied to the connected players at once. Native
 * getForcedGameType also forces nothing on hardcore worlds.
 */
@Mixin(IntegratedServer.class)
public abstract class IntegratedServerLanMixin implements LanServer {
    @Unique
    private static final Logger VBP$LOGGER = LogUtils.getLogger();

    @Shadow
    private int publishedPort;
    @Shadow
    @Nullable
    private GameType publishedGameType;
    @Shadow
    @Nullable
    private LanServerPinger lanPinger;
    @Shadow
    @Nullable
    private UUID uuid;
    @Shadow
    @Final
    private Minecraft minecraft;

    @Unique
    @Nullable
    private Boolean vbp$commandsForOthers;
    @Unique
    @Nullable
    private GameType vbp$keptGameType;

    @Shadow
    public abstract boolean isPublished();

    @Shadow
    public abstract boolean publishServer(@Nullable GameType gameMode, boolean cheats, int port);

    @Unique
    private IntegratedServer vbp$self() {
        return (IntegratedServer) (Object) this;
    }

    @Override
    public GameType vbp$gameTypeForOtherPlayers() {
        return MoreObjects.firstNonNull(this.publishedGameType, this.vbp$self().getWorldData().getGameType());
    }

    @Override
    public boolean vbp$hasGameTypeForOtherPlayers() {
        return this.publishedGameType != null;
    }

    @Override
    public void vbp$setGameTypeForOtherPlayers(GameType gameMode) {
        this.publishedGameType = gameMode;
        for (ServerPlayer player : this.vbp$self().getPlayerList().getPlayers()) {
            if (!this.vbp$self().isSingleplayerOwner(player.getGameProfile())) {
                player.setGameMode(gameMode);
            }
        }
    }

    @Override
    public boolean vbp$commandsAllowedForOtherPlayers() {
        return this.vbp$commandsForOthers != null ? this.vbp$commandsForOthers : this.vbp$self().getWorldData().isAllowCommands();
    }

    @Override
    public void vbp$setCommandsAllowedForOtherPlayers(boolean allowCommands) {
        this.vbp$commandsForOthers = allowCommands;
        this.vbp$updateCommandsAllowedForOtherPlayers();
    }

    /** Native updateCommandsAllowedForOtherPlayers: the flag, every player's permission level, the host's own level. */
    @Unique
    private void vbp$updateCommandsAllowedForOtherPlayers() {
        IntegratedServer server = this.vbp$self();
        server.getPlayerList().setAllowCommandsForAllPlayers(this.vbp$commandsAllowedForOtherPlayers());
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            server.getPlayerList().sendPlayerPermissionLevel(player);
        }
        if (this.minecraft.player != null) {
            this.minecraft.player.setPermissionLevel(server.getProfilePermissions(this.minecraft.player.getGameProfile()));
        }
    }

    @Override
    public boolean vbp$publish(int port) {
        if (this.isPublished()) {
            return false;
        }
        boolean published = this.publishServer(this.publishedGameType, this.vbp$commandsAllowedForOtherPlayers(), port);
        if (published) {
            this.vbp$updateCommandsAllowedForOtherPlayers();
        }
        return published;
    }

    @Override
    public boolean vbp$unpublish() {
        if (!this.isPublished()) {
            return false;
        }
        IntegratedServer server = this.vbp$self();
        VBP$LOGGER.info("Unpublishing integrated server (was on port {})", this.publishedPort);
        NativeLan.stopTcpServerListener(server.getConnection());
        Component reason = Component.translatable("multiplayer.disconnect.server_shutdown");
        for (ServerPlayer player : Lists.newArrayList(server.getPlayerList().getPlayers())) {
            if (!player.getUUID().equals(this.uuid)) {
                player.connection.disconnect(reason);
            }
        }
        server.getPlayerList().setAllowCommandsForAllPlayers(false);
        // Native teardownPublishedState.
        if (this.lanPinger != null) {
            this.lanPinger.interrupt();
            this.lanPinger = null;
        }
        this.publishedPort = -1;
        this.vbp$updateCommandsAllowedForOtherPlayers();
        return true;
    }

    @Inject(method = "getForcedGameType", at = @At("HEAD"), cancellable = true)
    private void vbp$noForcedGameTypeOnHardcore(CallbackInfoReturnable<GameType> cir) {
        if (NativeLan.on() && this.isPublished() && this.vbp$self().isHardcore()) {
            cir.setReturnValue(null);
        }
    }

    @Inject(method = "setDefaultGameType", at = @At("HEAD"))
    private void vbp$keepGameTypeForOthers(GameType gameMode, CallbackInfo ci) {
        this.vbp$keptGameType = this.publishedGameType;
    }

    @Inject(method = "setDefaultGameType", at = @At("TAIL"))
    private void vbp$restoreGameTypeForOthers(GameType gameMode, CallbackInfo ci) {
        if (NativeLan.on()) {
            this.publishedGameType = this.vbp$keptGameType;
        }
        this.vbp$keptGameType = null;
    }
}
