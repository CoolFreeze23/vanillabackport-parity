package com.coolfreeze23.vbparity.fmgmt.internalapi;

import com.coolfreeze23.vbparity.fmgmt.JsonRpcLogger;
import com.coolfreeze23.vbparity.fmgmt.NameAndId;
import com.coolfreeze23.vbparity.fmgmt.UserLists;
import com.coolfreeze23.vbparity.fmgmt.methods.ClientInfo;
import com.coolfreeze23.vbparity.fmgmt.notifications.NotificationManager;
import com.mojang.authlib.GameProfile;
import java.util.Collection;
import java.util.Objects;
import java.util.Optional;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import net.minecraft.server.players.ServerOpListEntry;
import net.neoforged.neoforge.event.EventHooks;

public class MinecraftOperatorListService {
    private final NotificationManager notificationManager;
    private final JsonRpcLogger jsonrpcLogger;

    public MinecraftOperatorListService(NotificationManager notificationManager, JsonRpcLogger jsonrpcLogger) {
        this.notificationManager = notificationManager;
        this.jsonrpcLogger = jsonrpcLogger;
    }

    private MinecraftServer server() {
        return Objects.requireNonNull(this.notificationManager.server());
    }

    public Collection<ServerOpListEntry> getEntries() {
        return this.server().getPlayerList().getOps().getEntries();
    }

    /** Native {@code PlayerList.op(nameAndId, permissions, canBypassPlayerLimit)}: missing values fall back to the server default and the old entry. */
    public void op(NameAndId nameAndId, Optional<Integer> permissionLevel, Optional<Boolean> canBypassPlayerLimit, ClientInfo clientInfo) {
        this.jsonrpcLogger.log(clientInfo, "Op '{}'", nameAndId);
        MinecraftServer server = this.server();
        PlayerList playerList = server.getPlayerList();
        GameProfile profile = nameAndId.toProfile();
        int level = permissionLevel.orElse(server.getOperatorUserPermissionLevel());
        if (EventHooks.onPermissionChanged(profile, level, playerList)) {
            return;
        }
        playerList.getOps().add(new ServerOpListEntry(profile, level, canBypassPlayerLimit.orElse(playerList.getOps().canBypassPlayerLimit(profile))));
        ServerPlayer player = playerList.getPlayer(nameAndId.id());
        if (player != null) {
            playerList.sendPlayerPermissionLevel(player);
        }
    }

    public void op(NameAndId nameAndId, ClientInfo clientInfo) {
        this.op(nameAndId, Optional.empty(), Optional.empty(), clientInfo);
    }

    public void deop(NameAndId nameAndId, ClientInfo clientInfo) {
        this.jsonrpcLogger.log(clientInfo, "Deop '{}'", nameAndId);
        PlayerList playerList = this.server().getPlayerList();
        GameProfile profile = nameAndId.toProfile();
        if (UserLists.contains(playerList.getOps(), profile)) {
            playerList.deop(profile);
        }
    }

    public void clear(ClientInfo clientInfo) {
        this.jsonrpcLogger.log(clientInfo, "Clear operator list");
        UserLists.clear(this.server().getPlayerList().getOps());
    }
}
