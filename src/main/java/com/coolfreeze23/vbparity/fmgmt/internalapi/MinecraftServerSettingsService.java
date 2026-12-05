package com.coolfreeze23.vbparity.fmgmt.internalapi;

import com.coolfreeze23.vbparity.fmgmt.JsonRpcLogger;
import com.coolfreeze23.vbparity.fmgmt.ManagementProperties;
import com.coolfreeze23.vbparity.fmgmt.ServerProperties;
import com.coolfreeze23.vbparity.fmgmt.UserLists;
import com.coolfreeze23.vbparity.fmgmt.methods.ClientInfo;
import com.coolfreeze23.vbparity.fmgmt.mixin.PlayerListMaxPlayersAccessor;
import com.coolfreeze23.vbparity.fmgmt.notifications.NotificationManager;
import com.coolfreeze23.vbparity.fmgmt.rules.PermissionLevel;
import com.coolfreeze23.vbparity.systems.core.PauseWhenEmpty;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.dedicated.DedicatedServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameType;
import org.jetbrains.annotations.Nullable;

/**
 * The current game's server settings service. Every setter writes its key into server.properties the way the current
 * game's mutable properties do (via {@code DedicatedServerSettings.update}), and applies the value to the running server.
 */
public class MinecraftServerSettingsService {
    private final NotificationManager notificationManager;
    private final JsonRpcLogger jsonrpcLogger;

    public MinecraftServerSettingsService(NotificationManager notificationManager, JsonRpcLogger jsonrpcLogger) {
        this.notificationManager = notificationManager;
        this.jsonrpcLogger = jsonrpcLogger;
    }

    private DedicatedServer server() {
        MinecraftServer server = this.notificationManager.server();
        if (server instanceof DedicatedServer dedicated) {
            return dedicated;
        }
        throw new IllegalStateException("Server settings need a dedicated server");
    }

    public boolean isAutoSave() {
        for (ServerLevel level : this.server().getAllLevels()) {
            if (level != null && !level.noSave) {
                return true;
            }
        }
        return false;
    }

    public boolean setAutoSave(boolean enabled, ClientInfo clientInfo) {
        this.jsonrpcLogger.log(clientInfo, "Update autosave from {} to {}", this.isAutoSave(), enabled);
        for (ServerLevel level : this.server().getAllLevels()) {
            if (level != null && level.noSave == enabled) {
                level.noSave = !enabled;
            }
        }
        return this.isAutoSave();
    }

    public Difficulty getDifficulty() {
        return this.server().getWorldData().getDifficulty();
    }

    public Difficulty setDifficulty(Difficulty difficulty, ClientInfo clientInfo) {
        this.jsonrpcLogger.log(clientInfo, "Update difficulty from '{}' to '{}'", this.getDifficulty(), difficulty);
        DedicatedServer server = this.server();
        ServerProperties.set(server, "difficulty", difficulty.getKey());
        server.setDifficulty(server.getProperties().difficulty, true);
        return this.getDifficulty();
    }

    public boolean isEnforceWhitelist() {
        return this.server().isEnforceWhitelist();
    }

    public boolean setEnforceWhitelist(boolean enforce, ClientInfo clientInfo) {
        this.jsonrpcLogger.log(clientInfo, "Update enforce allowlist from {} to {}", this.isEnforceWhitelist(), enforce);
        DedicatedServer server = this.server();
        ServerProperties.set(server, "enforce-whitelist", Boolean.toString(enforce));
        server.setEnforceWhitelist(enforce);
        UserLists.kickUnlistedPlayers(server);
        return this.isEnforceWhitelist();
    }

    public boolean isUsingWhitelist() {
        return this.server().getPlayerList().isUsingWhitelist();
    }

    public boolean setUsingWhitelist(boolean use, ClientInfo clientInfo) {
        this.jsonrpcLogger.log(clientInfo, "Update using allowlist from {} to {}", this.isUsingWhitelist(), use);
        DedicatedServer server = this.server();
        // DedicatedPlayerList writes white-list into server.properties.
        server.getPlayerList().setUsingWhiteList(use);
        UserLists.kickUnlistedPlayers(server);
        return this.isUsingWhitelist();
    }

    public int getMaxPlayers() {
        return this.server().getMaxPlayers();
    }

    public int setMaxPlayers(int maxPlayers, ClientInfo clientInfo) {
        this.jsonrpcLogger.log(clientInfo, "Update max players from {} to {}", this.getMaxPlayers(), maxPlayers);
        DedicatedServer server = this.server();
        ServerProperties.set(server, "max-players", Integer.toString(maxPlayers));
        ((PlayerListMaxPlayersAccessor) server.getPlayerList()).vbp$setMaxPlayers(server.getProperties().maxPlayers);
        return this.getMaxPlayers();
    }

    public int getPauseWhenEmptySeconds() {
        return PauseWhenEmpty.seconds(this.server());
    }

    public int setPauseWhenEmptySeconds(int emptySeconds, ClientInfo clientInfo) {
        this.jsonrpcLogger.log(clientInfo, "Update pause when empty from {} seconds to {} seconds", this.getPauseWhenEmptySeconds(), emptySeconds);
        ServerProperties.set(this.server(), "pause-when-empty-seconds", Integer.toString(emptySeconds));
        return this.getPauseWhenEmptySeconds();
    }

    public int getPlayerIdleTimeout() {
        return this.server().getPlayerIdleTimeout();
    }

    public int setPlayerIdleTimeout(int idleTime, ClientInfo clientInfo) {
        this.jsonrpcLogger.log(clientInfo, "Update player idle timeout from {} minutes to {} minutes", this.getPlayerIdleTimeout(), idleTime);
        // DedicatedServer writes player-idle-timeout into server.properties.
        this.server().setPlayerIdleTimeout(idleTime);
        return this.getPlayerIdleTimeout();
    }

    public boolean allowFlight() {
        return this.server().isFlightAllowed();
    }

    public boolean setAllowFlight(boolean allow, ClientInfo clientInfo) {
        this.jsonrpcLogger.log(clientInfo, "Update allow flight from {} to {}", this.allowFlight(), allow);
        DedicatedServer server = this.server();
        ServerProperties.set(server, "allow-flight", Boolean.toString(allow));
        server.setFlightAllowed(server.getProperties().allowFlight);
        return this.allowFlight();
    }

    public int getSpawnProtectionRadius() {
        return this.server().getSpawnProtectionRadius();
    }

    public int setSpawnProtectionRadius(int spawnProtection, ClientInfo clientInfo) {
        this.jsonrpcLogger.log(clientInfo, "Update spawn protection radius from {} to {}", this.getSpawnProtectionRadius(), spawnProtection);
        ServerProperties.set(this.server(), "spawn-protection", Integer.toString(spawnProtection));
        return this.getSpawnProtectionRadius();
    }

    public String getMotd() {
        return this.server().getMotd();
    }

    public String setMotd(String motd, ClientInfo clientInfo) {
        this.jsonrpcLogger.log(clientInfo, "Update MOTD from '{}' to '{}'", this.getMotd(), motd);
        DedicatedServer server = this.server();
        ServerProperties.set(server, "motd", motd);
        server.setMotd(server.getProperties().motd);
        return this.getMotd();
    }

    public boolean forceGameMode() {
        return this.server().getProperties().forceGameMode;
    }

    public boolean setForceGameMode(boolean force, ClientInfo clientInfo) {
        this.jsonrpcLogger.log(clientInfo, "Update force game mode from {} to {}", this.forceGameMode(), force);
        DedicatedServer server = this.server();
        ServerProperties.set(server, "force-gamemode", Boolean.toString(force));
        enforceGameTypeForPlayers(server, server.getForcedGameType());
        return this.forceGameMode();
    }

    public GameType getGameMode() {
        return this.server().getProperties().gamemode;
    }

    public GameType setGameMode(GameType gameMode, ClientInfo clientInfo) {
        this.jsonrpcLogger.log(clientInfo, "Update game mode from '{}' to '{}'", this.getGameMode(), gameMode);
        DedicatedServer server = this.server();
        ServerProperties.set(server, "gamemode", gameMode.getName());
        server.getWorldData().setGameType(this.getGameMode());
        enforceGameTypeForPlayers(server, server.getForcedGameType());
        return this.getGameMode();
    }

    private static void enforceGameTypeForPlayers(MinecraftServer server, @Nullable GameType gameType) {
        if (gameType != null) {
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                player.setGameMode(gameType);
            }
        }
    }

    public int getViewDistance() {
        return this.server().getProperties().viewDistance;
    }

    public int setViewDistance(int viewDistance, ClientInfo clientInfo) {
        this.jsonrpcLogger.log(clientInfo, "Update view distance from {} to {}", this.getViewDistance(), viewDistance);
        DedicatedServer server = this.server();
        ServerProperties.set(server, "view-distance", Integer.toString(viewDistance));
        server.getPlayerList().setViewDistance(viewDistance);
        return this.getViewDistance();
    }

    public int getSimulationDistance() {
        return this.server().getProperties().simulationDistance;
    }

    public int setSimulationDistance(int simulationDistance, ClientInfo clientInfo) {
        this.jsonrpcLogger.log(clientInfo, "Update simulation distance from {} to {}", this.getSimulationDistance(), simulationDistance);
        DedicatedServer server = this.server();
        ServerProperties.set(server, "simulation-distance", Integer.toString(simulationDistance));
        server.getPlayerList().setSimulationDistance(simulationDistance);
        return this.getSimulationDistance();
    }

    public boolean acceptsTransfers() {
        return this.server().acceptsTransfers();
    }

    public boolean setAcceptsTransfers(boolean accept, ClientInfo clientInfo) {
        this.jsonrpcLogger.log(clientInfo, "Update accepts transfers from {} to {}", this.acceptsTransfers(), accept);
        ServerProperties.set(this.server(), "accepts-transfers", Boolean.toString(accept));
        return this.acceptsTransfers();
    }

    public int getStatusHeartbeatInterval() {
        return ManagementProperties.of(this.server()).vbp$statusHeartbeatInterval();
    }

    public int setStatusHeartbeatInterval(int statusHeartbeatInterval, ClientInfo clientInfo) {
        DedicatedServer server = this.server();
        com.coolfreeze23.vbparity.fmgmt.ManagementServer managementServer = com.coolfreeze23.vbparity.fmgmt.ManagementHooks.managementServer();
        if (managementServer != null && managementServer.scheduleHeartbeat(this.notificationManager, statusHeartbeatInterval)) {
            ServerProperties.set(server, "status-heartbeat-interval", Integer.toString(statusHeartbeatInterval));
            this.jsonrpcLogger.log(clientInfo, "Updated status heartbeat interval from {} to {}", this.getStatusHeartbeatInterval(), statusHeartbeatInterval);
        } else {
            this.jsonrpcLogger.log(
                clientInfo,
                "The heartbeat interval was not updated to the new value of {} seconds as the json rpc server is null or a pre-existing heartbeat failed to get canceled",
                statusHeartbeatInterval
            );
        }
        return this.getStatusHeartbeatInterval();
    }

    public int getOperatorUserPermissions() {
        return PermissionLevel.clamp(this.server().getOperatorUserPermissionLevel());
    }

    public int setOperatorUserPermissions(int level, ClientInfo clientInfo) {
        this.jsonrpcLogger.log(clientInfo, "Update operator user permission level from {} to {}", this.getOperatorUserPermissions(), level);
        ServerProperties.set(this.server(), "op-permission-level", Integer.toString(PermissionLevel.clamp(level)));
        return this.getOperatorUserPermissions();
    }

    public boolean hidesOnlinePlayers() {
        return this.server().hidesOnlinePlayers();
    }

    public boolean setHidesOnlinePlayers(boolean hide, ClientInfo clientInfo) {
        this.jsonrpcLogger.log(clientInfo, "Update hides online players from {} to {}", this.hidesOnlinePlayers(), hide);
        ServerProperties.set(this.server(), "hide-online-players", Boolean.toString(hide));
        return this.hidesOnlinePlayers();
    }

    public boolean repliesToStatus() {
        return this.server().repliesToStatus();
    }

    public boolean setRepliesToStatus(boolean enable, ClientInfo clientInfo) {
        this.jsonrpcLogger.log(clientInfo, "Update replies to status from {} to {}", this.repliesToStatus(), enable);
        ServerProperties.set(this.server(), "enable-status", Boolean.toString(enable));
        return this.repliesToStatus();
    }

    public int getEntityBroadcastRangePercentage() {
        return this.server().getProperties().entityBroadcastRangePercentage;
    }

    public int setEntityBroadcastRangePercentage(int percentage, ClientInfo clientInfo) {
        this.jsonrpcLogger.log(clientInfo, "Update entity broadcast range percentage from {}% to {}%", this.getEntityBroadcastRangePercentage(), percentage);
        ServerProperties.set(this.server(), "entity-broadcast-range-percentage", Integer.toString(percentage));
        return this.getEntityBroadcastRangePercentage();
    }
}
