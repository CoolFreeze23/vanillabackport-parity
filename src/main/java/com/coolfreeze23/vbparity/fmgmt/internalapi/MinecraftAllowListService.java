package com.coolfreeze23.vbparity.fmgmt.internalapi;

import com.coolfreeze23.vbparity.fmgmt.JsonRpcLogger;
import com.coolfreeze23.vbparity.fmgmt.NameAndId;
import com.coolfreeze23.vbparity.fmgmt.UserLists;
import com.coolfreeze23.vbparity.fmgmt.methods.ClientInfo;
import com.coolfreeze23.vbparity.fmgmt.notifications.NotificationManager;
import java.util.Collection;
import java.util.Objects;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.players.UserWhiteListEntry;

public class MinecraftAllowListService {
    private final NotificationManager notificationManager;
    private final JsonRpcLogger jsonrpcLogger;

    public MinecraftAllowListService(NotificationManager notificationManager, JsonRpcLogger jsonrpcLogger) {
        this.notificationManager = notificationManager;
        this.jsonrpcLogger = jsonrpcLogger;
    }

    private MinecraftServer server() {
        return Objects.requireNonNull(this.notificationManager.server());
    }

    public Collection<UserWhiteListEntry> getEntries() {
        return this.server().getPlayerList().getWhiteList().getEntries();
    }

    public void add(UserWhiteListEntry infos, ClientInfo clientInfo) {
        this.jsonrpcLogger.log(clientInfo, "Add player '{}' to allowlist", UserLists.nameAndId(UserLists.user(infos)));
        this.server().getPlayerList().getWhiteList().add(infos);
    }

    public void clear(ClientInfo clientInfo) {
        this.jsonrpcLogger.log(clientInfo, "Clear allowlist");
        UserLists.clear(this.server().getPlayerList().getWhiteList());
    }

    public void remove(NameAndId nameAndId, ClientInfo clientInfo) {
        this.jsonrpcLogger.log(clientInfo, "Remove player '{}' from allowlist", nameAndId);
        this.server().getPlayerList().getWhiteList().remove(nameAndId.toProfile());
    }

    public void kickUnlistedPlayers(ClientInfo clientInfo) {
        this.jsonrpcLogger.log(clientInfo, "Kick unlisted players");
        UserLists.kickUnlistedPlayers(this.server());
    }
}
