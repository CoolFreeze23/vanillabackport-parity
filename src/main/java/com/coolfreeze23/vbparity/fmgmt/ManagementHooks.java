package com.coolfreeze23.vbparity.fmgmt;

import com.coolfreeze23.vbparity.fmgmt.notifications.NotificationManager;
import com.coolfreeze23.vbparity.fmgmt.notifications.ServerActivityMonitor;
import com.coolfreeze23.vbparity.fmgmt.rules.RpcGameRules;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.systems.core.Sw;
import com.coolfreeze23.vbparity.systems.core.mixin.GameRulesTypesAccessor;
import com.mojang.authlib.GameProfile;
import com.mojang.logging.LogUtils;
import java.util.Map;
import java.util.Objects;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.dedicated.DedicatedServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.BanListEntry;
import net.minecraft.server.players.IpBanListEntry;
import net.minecraft.server.players.PlayerList;
import net.minecraft.server.players.ServerOpListEntry;
import net.minecraft.server.players.StoredUserEntry;
import net.minecraft.server.players.StoredUserList;
import net.minecraft.server.players.UserBanListEntry;
import net.minecraft.world.level.GameRules;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

/**
 * Where the 1.21.1 server reports to the management server: the places the current game calls its
 * {@code NotificationManager} (list changes, game rules, joins and leaves, saves, start and stop, login activity) and the
 * server's {@code jsonRpcServer} and {@code serverActivityMonitor}. Inactive (every hook returns at once) unless a
 * management server runs.
 */
public final class ManagementHooks {
    private static final Logger LOGGER = LogUtils.getLogger();
    @Nullable
    private static volatile NotificationManager notificationManager;
    @Nullable
    private static volatile ManagementServer managementServer;
    @Nullable
    private static volatile ServerActivityMonitor activityMonitor;

    private ManagementHooks() {
    }

    /** Dedicated server start: the current game's {@code JsonRpc.create} with this server's properties. */
    public static void startDedicated(DedicatedServer server) {
        if (!Sw.on(ParityConfig.NATIVE_MANAGEMENT_SERVER) || managementServer != null) {
            return;
        }
        start(server, ManagementProperties.of(server));
    }

    /**
     * Starts a management server for {@code server} with the given properties (the dedicated path, and GameTests on the
     * GameTest server). Returns null when the switch is off or the properties leave it disabled.
     */
    @Nullable
    public static ManagementServer start(MinecraftServer server, ManagementProperties properties) {
        if (!Sw.on(ParityConfig.NATIVE_MANAGEMENT_SERVER)) {
            return null;
        }
        NotificationManager manager = new NotificationManager();
        ManagementServer created = JsonRpc.create(properties, manager);
        if (created == null) {
            return null;
        }
        manager.setServer(server);
        activityMonitor = new ServerActivityMonitor(manager, 30);
        managementServer = created;
        notificationManager = manager;
        return created;
    }

    public static void stop() {
        ManagementServer server = managementServer;
        notificationManager = null;
        activityMonitor = null;
        managementServer = null;
        if (server != null) {
            try {
                server.stop(true);
            } catch (InterruptedException e) {
                LOGGER.error("Interrupted while stopping the management server", e);
            }
        }
    }

    @Nullable
    public static ManagementServer managementServer() {
        return managementServer;
    }

    @Nullable
    public static NotificationManager notificationManager() {
        return notificationManager;
    }

    // ---- server lifecycle ----

    public static void serverStarted() {
        NotificationManager manager = notificationManager;
        if (manager != null) {
            manager.serverStarted();
        }
    }

    public static void serverShuttingDown() {
        NotificationManager manager = notificationManager;
        if (manager != null) {
            manager.serverShuttingDown();
        }
    }

    public static void saveStarted(MinecraftServer server) {
        NotificationManager manager = managerFor(server);
        if (manager != null) {
            manager.serverSaveStarted();
        }
    }

    public static void saveCompleted(MinecraftServer server) {
        NotificationManager manager = managerFor(server);
        if (manager != null) {
            manager.serverSaveCompleted();
        }
    }

    public static void tickServer(MinecraftServer server) {
        ManagementServer rpc = managementServer;
        if (rpc != null && managerFor(server) != null) {
            rpc.tick();
        }
    }

    public static void tickChildren(MinecraftServer server) {
        ServerActivityMonitor monitor = activityMonitor;
        if (monitor != null && managerFor(server) != null) {
            monitor.tick();
        }
    }

    public static void reportLoginActivity() {
        ServerActivityMonitor monitor = activityMonitor;
        if (monitor != null) {
            monitor.reportLoginActivity();
        }
    }

    public static void playerJoined(ServerPlayer player) {
        NotificationManager manager = managerFor(player.server);
        if (manager != null) {
            manager.playerJoined(player);
        }
    }

    public static void playerLeft(ServerPlayer player) {
        NotificationManager manager = managerFor(player.server);
        if (manager != null) {
            manager.playerLeft(player);
        }
    }

    @Nullable
    private static NotificationManager managerFor(@Nullable MinecraftServer server) {
        NotificationManager manager = notificationManager;
        return manager != null && server != null && manager.server() == server ? manager : null;
    }

    // ---- game rules ----

    /** {@code GameRules.Value.onChanged}: the current game's {@code onGameRuleChanged} for rules it has. */
    public static void gameRuleChanged(GameRules.Type<?> type, GameRules.Value<?> value, @Nullable MinecraftServer server) {
        NotificationManager manager = managerFor(server);
        if (manager == null) {
            return;
        }
        GameRules.Key<?> key = null;
        for (Map.Entry<GameRules.Key<?>, GameRules.Type<?>> entry : GameRulesTypesAccessor.vbp$types().entrySet()) {
            if (entry.getValue() == type) {
                key = entry.getKey();
                break;
            }
        }
        if (key == null) {
            return;
        }
        RpcGameRules.Bound bound = RpcGameRules.byLegacyKey(key);
        if (bound != null) {
            manager.onGameRuleChanged(bound.rule(), RpcGameRules.nativeValue(value, bound.inverted()));
        }
    }

    // ---- user lists ----

    /**
     * After {@code StoredUserList.add}: the current game notifies unless the new entry equals the one it replaces (only
     * ban entries define equality there).
     */
    public static void onAdded(StoredUserList<?, ?> list, StoredUserEntry<?> entry, @Nullable StoredUserEntry<?> previous) {
        NotificationManager manager = notificationManager;
        MinecraftServer server = manager == null ? null : manager.server();
        if (server == null || nativeEquals(entry, previous) || UserLists.user(entry) == null) {
            return;
        }
        PlayerList players = server.getPlayerList();
        if (list == players.getWhiteList()) {
            manager.playerAddedToAllowlist(new NameAndId((GameProfile) UserLists.user(entry)));
        } else if (list == players.getOps()) {
            manager.playerOped((ServerOpListEntry) entry);
        } else if (list == players.getBans()) {
            manager.playerBanned((UserBanListEntry) entry);
        } else if (list == players.getIpBans()) {
            manager.ipBanned((IpBanListEntry) entry);
        }
    }

    /** After {@code StoredUserList.remove} removed {@code entry} for {@code user} (or a clear removed it). */
    public static void onRemoved(StoredUserList<?, ?> list, Object user, StoredUserEntry<?> entry) {
        NotificationManager manager = notificationManager;
        MinecraftServer server = manager == null ? null : manager.server();
        if (server == null) {
            return;
        }
        PlayerList players = server.getPlayerList();
        if (list == players.getWhiteList()) {
            manager.playerRemovedFromAllowlist(new NameAndId((GameProfile) user));
        } else if (list == players.getOps()) {
            manager.playerDeoped((ServerOpListEntry) entry);
        } else if (list == players.getBans()) {
            manager.playerUnbanned(new NameAndId((GameProfile) user));
        } else if (list == players.getIpBans()) {
            manager.ipUnbanned((String) user);
        }
    }

    /** The current game's {@code BanListEntry.equals} (source, expiry, reason, user); other entries use identity. */
    private static boolean nativeEquals(StoredUserEntry<?> entry, @Nullable StoredUserEntry<?> previous) {
        if (entry == previous) {
            return true;
        }
        if (previous == null || entry.getClass() != previous.getClass() || !(entry instanceof BanListEntry<?> a)) {
            return false;
        }
        BanListEntry<?> b = (BanListEntry<?>) previous;
        return Objects.equals(a.getSource(), b.getSource())
            && Objects.equals(a.getExpires(), b.getExpires())
            && Objects.equals(a.getReason(), b.getReason())
            && Objects.equals(UserLists.user(a), UserLists.user(b));
    }
}
