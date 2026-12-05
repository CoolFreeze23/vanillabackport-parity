package com.coolfreeze23.vbparity.fmgmt.notifications;

import com.coolfreeze23.vbparity.fmgmt.NameAndId;
import com.coolfreeze23.vbparity.fmgmt.rules.RpcGameRules;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.IpBanListEntry;
import net.minecraft.server.players.ServerOpListEntry;
import net.minecraft.server.players.UserBanListEntry;
import org.jetbrains.annotations.Nullable;

/** The current game's {@code NotificationManager}: fans server events out to the registered services. */
public class NotificationManager implements NotificationService {
    private final List<NotificationService> notificationServices = new CopyOnWriteArrayList<>();
    @Nullable
    private MinecraftServer server;

    public void registerService(NotificationService notificationService) {
        this.notificationServices.add(notificationService);
    }

    public void setServer(MinecraftServer server) {
        if (this.server != null) {
            throw new IllegalStateException("Server already set");
        } else {
            this.server = server;
        }
    }

    @Nullable
    public MinecraftServer server() {
        return this.server;
    }

    @Override
    public void playerJoined(ServerPlayer player) {
        this.notificationServices.forEach(s -> s.playerJoined(player));
    }

    @Override
    public void playerLeft(ServerPlayer player) {
        this.notificationServices.forEach(s -> s.playerLeft(player));
    }

    @Override
    public void serverStarted() {
        this.notificationServices.forEach(NotificationService::serverStarted);
    }

    @Override
    public void serverShuttingDown() {
        this.notificationServices.forEach(NotificationService::serverShuttingDown);
    }

    @Override
    public void serverSaveStarted() {
        this.notificationServices.forEach(NotificationService::serverSaveStarted);
    }

    @Override
    public void serverSaveCompleted() {
        this.notificationServices.forEach(NotificationService::serverSaveCompleted);
    }

    @Override
    public void serverActivityOccured() {
        this.notificationServices.forEach(NotificationService::serverActivityOccured);
    }

    @Override
    public void playerOped(ServerOpListEntry operator) {
        this.notificationServices.forEach(s -> s.playerOped(operator));
    }

    @Override
    public void playerDeoped(ServerOpListEntry operator) {
        this.notificationServices.forEach(s -> s.playerDeoped(operator));
    }

    @Override
    public void playerAddedToAllowlist(NameAndId player) {
        this.notificationServices.forEach(s -> s.playerAddedToAllowlist(player));
    }

    @Override
    public void playerRemovedFromAllowlist(NameAndId player) {
        this.notificationServices.forEach(s -> s.playerRemovedFromAllowlist(player));
    }

    @Override
    public void ipBanned(IpBanListEntry ban) {
        this.notificationServices.forEach(s -> s.ipBanned(ban));
    }

    @Override
    public void ipUnbanned(String ip) {
        this.notificationServices.forEach(s -> s.ipUnbanned(ip));
    }

    @Override
    public void playerBanned(UserBanListEntry ban) {
        this.notificationServices.forEach(s -> s.playerBanned(ban));
    }

    @Override
    public void playerUnbanned(NameAndId player) {
        this.notificationServices.forEach(s -> s.playerUnbanned(player));
    }

    @Override
    public void onGameRuleChanged(RpcGameRules.Rule gameRule, Object value) {
        this.notificationServices.forEach(s -> s.onGameRuleChanged(gameRule, value));
    }

    @Override
    public void statusHeartbeat() {
        this.notificationServices.forEach(NotificationService::statusHeartbeat);
    }
}
