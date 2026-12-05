package com.coolfreeze23.vbparity.fmgmt.notifications;

import com.coolfreeze23.vbparity.fmgmt.NameAndId;
import com.coolfreeze23.vbparity.fmgmt.rules.RpcGameRules;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.IpBanListEntry;
import net.minecraft.server.players.ServerOpListEntry;
import net.minecraft.server.players.UserBanListEntry;

/** The current game's server event notifications. */
public interface NotificationService {
    void playerJoined(ServerPlayer player);

    void playerLeft(ServerPlayer player);

    void serverStarted();

    void serverShuttingDown();

    void serverSaveStarted();

    void serverSaveCompleted();

    void serverActivityOccured();

    void playerOped(ServerOpListEntry operator);

    void playerDeoped(ServerOpListEntry operator);

    void playerAddedToAllowlist(NameAndId player);

    void playerRemovedFromAllowlist(NameAndId player);

    void ipBanned(IpBanListEntry ban);

    void ipUnbanned(String ip);

    void playerBanned(UserBanListEntry ban);

    void playerUnbanned(NameAndId player);

    void onGameRuleChanged(RpcGameRules.Rule gameRule, Object value);

    void statusHeartbeat();
}
