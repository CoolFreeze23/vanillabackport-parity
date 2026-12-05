package com.coolfreeze23.vbparity.fmgmt.internalapi;

import com.coolfreeze23.vbparity.fmgmt.JsonRpcLogger;
import com.coolfreeze23.vbparity.fmgmt.notifications.NotificationManager;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;
import net.minecraft.server.MinecraftServer;

/** The current game's {@code MinecraftApi}: the services the management methods call. */
public class MinecraftApi {
    private final NotificationManager notificationManager;
    private final MinecraftAllowListService allowListService;
    private final MinecraftBanListService banListService;
    private final MinecraftPlayerListService playerListService;
    private final MinecraftGameRuleService gameRuleService;
    private final MinecraftOperatorListService operatorListService;
    private final MinecraftServerSettingsService serverSettingsService;
    private final MinecraftServerStateService serverStateService;

    private MinecraftApi(NotificationManager notificationManager, JsonRpcLogger logger) {
        this.notificationManager = notificationManager;
        this.allowListService = new MinecraftAllowListService(notificationManager, logger);
        this.banListService = new MinecraftBanListService(notificationManager, logger);
        this.playerListService = new MinecraftPlayerListService(notificationManager, logger);
        this.gameRuleService = new MinecraftGameRuleService(notificationManager, logger);
        this.operatorListService = new MinecraftOperatorListService(notificationManager, logger);
        this.serverSettingsService = new MinecraftServerSettingsService(notificationManager, logger);
        this.serverStateService = new MinecraftServerStateService(notificationManager, logger);
    }

    public static MinecraftApi of(NotificationManager notificationManager) {
        return new MinecraftApi(notificationManager, new JsonRpcLogger());
    }

    private MinecraftServer server() {
        return Objects.requireNonNull(this.notificationManager.server());
    }

    public <V> CompletableFuture<V> submit(Supplier<V> supplier) {
        return this.server().submit(supplier);
    }

    public CompletableFuture<Void> submit(Runnable runnable) {
        return this.server().submit(runnable);
    }

    public MinecraftAllowListService allowListService() {
        return this.allowListService;
    }

    public MinecraftBanListService banListService() {
        return this.banListService;
    }

    public MinecraftPlayerListService playerListService() {
        return this.playerListService;
    }

    public MinecraftGameRuleService gameRuleService() {
        return this.gameRuleService;
    }

    public MinecraftOperatorListService operatorListService() {
        return this.operatorListService;
    }

    public MinecraftServerSettingsService serverSettingsService() {
        return this.serverSettingsService;
    }

    public MinecraftServerStateService serverStateService() {
        return this.serverStateService;
    }

    public NotificationManager notificationManager() {
        return this.notificationManager;
    }
}
