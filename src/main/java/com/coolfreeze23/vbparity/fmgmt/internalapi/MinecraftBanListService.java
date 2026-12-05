package com.coolfreeze23.vbparity.fmgmt.internalapi;

import com.coolfreeze23.vbparity.fmgmt.JsonRpcLogger;
import com.coolfreeze23.vbparity.fmgmt.NameAndId;
import com.coolfreeze23.vbparity.fmgmt.UserLists;
import com.coolfreeze23.vbparity.fmgmt.methods.ClientInfo;
import com.coolfreeze23.vbparity.fmgmt.notifications.NotificationManager;
import java.util.Collection;
import java.util.Objects;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.players.IpBanListEntry;
import net.minecraft.server.players.UserBanListEntry;

public class MinecraftBanListService {
    private final NotificationManager notificationManager;
    private final JsonRpcLogger jsonrpcLogger;

    public MinecraftBanListService(NotificationManager notificationManager, JsonRpcLogger jsonrpcLogger) {
        this.notificationManager = notificationManager;
        this.jsonrpcLogger = jsonrpcLogger;
    }

    private MinecraftServer server() {
        return Objects.requireNonNull(this.notificationManager.server());
    }

    public void addUserBan(UserBanListEntry ban, ClientInfo clientInfo) {
        this.jsonrpcLogger.log(clientInfo, "Add player '{}' to banlist. Reason: '{}'", ban.getDisplayName().getString(), ban.getReason());
        this.server().getPlayerList().getBans().add(ban);
    }

    public void removeUserBan(NameAndId nameAndId, ClientInfo clientInfo) {
        this.jsonrpcLogger.log(clientInfo, "Remove player '{}' from banlist", nameAndId);
        this.server().getPlayerList().getBans().remove(nameAndId.toProfile());
    }

    public void clearUserBans(ClientInfo clientInfo) {
        UserLists.clear(this.server().getPlayerList().getBans());
    }

    public Collection<UserBanListEntry> getUserBanEntries() {
        return this.server().getPlayerList().getBans().getEntries();
    }

    public Collection<IpBanListEntry> getIpBanEntries() {
        return this.server().getPlayerList().getIpBans().getEntries();
    }

    public void addIpBan(IpBanListEntry ipBanEntry, ClientInfo clientInfo) {
        this.jsonrpcLogger.log(clientInfo, "Add ip '{}' to ban list", UserLists.user(ipBanEntry));
        this.server().getPlayerList().getIpBans().add(ipBanEntry);
    }

    public void clearIpBans(ClientInfo clientInfo) {
        this.jsonrpcLogger.log(clientInfo, "Clear ip ban list");
        UserLists.clear(this.server().getPlayerList().getIpBans());
    }

    public void removeIpBan(String ip, ClientInfo clientInfo) {
        this.jsonrpcLogger.log(clientInfo, "Remove ip '{}' from ban list", ip);
        this.server().getPlayerList().getIpBans().remove(ip);
    }
}
