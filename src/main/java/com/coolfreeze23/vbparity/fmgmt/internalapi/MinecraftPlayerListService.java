package com.coolfreeze23.vbparity.fmgmt.internalapi;

import com.coolfreeze23.vbparity.fmgmt.JsonRpcLogger;
import com.coolfreeze23.vbparity.fmgmt.NameAndId;
import com.coolfreeze23.vbparity.fmgmt.methods.ClientInfo;
import com.coolfreeze23.vbparity.fmgmt.notifications.NotificationManager;
import com.mojang.authlib.yggdrasil.ProfileResult;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import net.minecraft.Util;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.GameProfileCache;
import org.jetbrains.annotations.Nullable;

public class MinecraftPlayerListService {
    private final NotificationManager notificationManager;
    private final JsonRpcLogger jsonRpcLogger;

    public MinecraftPlayerListService(NotificationManager notificationManager, JsonRpcLogger jsonRpcLogger) {
        this.notificationManager = notificationManager;
        this.jsonRpcLogger = jsonRpcLogger;
    }

    private MinecraftServer server() {
        return Objects.requireNonNull(this.notificationManager.server());
    }

    public List<ServerPlayer> getPlayers() {
        return this.server().getPlayerList().getPlayers();
    }

    @Nullable
    public ServerPlayer getPlayer(UUID uuid) {
        return this.server().getPlayerList().getPlayer(uuid);
    }

    /** Native lookup order: a known id from the name cache, else the session service; a name through the name cache. */
    public CompletableFuture<Optional<NameAndId>> getUser(Optional<UUID> id, Optional<String> name) {
        if (id.isPresent()) {
            Optional<NameAndId> nameAndId = this.getCachedUserById(id.get());
            return nameAndId.isPresent()
                ? CompletableFuture.completedFuture(nameAndId)
                : CompletableFuture.supplyAsync(() -> this.fetchUserById(id.get()), Util.nonCriticalIoPool());
        } else {
            return name.isPresent()
                ? CompletableFuture.supplyAsync(() -> this.fetchUserByName(name.get()), Util.nonCriticalIoPool())
                : CompletableFuture.completedFuture(Optional.empty());
        }
    }

    public Optional<NameAndId> fetchUserByName(String name) {
        GameProfileCache cache = this.server().getProfileCache();
        return cache == null ? Optional.empty() : cache.get(name).map(NameAndId::new);
    }

    public Optional<NameAndId> fetchUserById(UUID id) {
        ProfileResult result = this.server().getSessionService().fetchProfile(id, true);
        return Optional.ofNullable(result).map(profile -> new NameAndId(profile.profile()));
    }

    public Optional<NameAndId> getCachedUserById(UUID id) {
        GameProfileCache cache = this.server().getProfileCache();
        return cache == null ? Optional.empty() : cache.get(id).map(NameAndId::new);
    }

    public Optional<ServerPlayer> getPlayer(Optional<UUID> id, Optional<String> name) {
        if (id.isPresent()) {
            return Optional.ofNullable(this.server().getPlayerList().getPlayer(id.get()));
        } else {
            return name.isPresent() ? Optional.ofNullable(this.server().getPlayerList().getPlayerByName(name.get())) : Optional.empty();
        }
    }

    public List<ServerPlayer> getPlayersWithAddress(String ip) {
        List<ServerPlayer> result = new ArrayList<>();
        for (ServerPlayer player : this.server().getPlayerList().getPlayers()) {
            if (player.getIpAddress().equals(ip)) {
                result.add(player);
            }
        }
        return result;
    }

    /**
     * Native removes the player from the list before disconnecting them. Here the disconnect that follows removes them
     * on this (main) thread at once, so the list is not touched twice (no second logged-out event).
     */
    public void remove(ServerPlayer serverPlayer, ClientInfo clientInfo) {
        this.jsonRpcLogger.log(clientInfo, "Remove player '{}'", serverPlayer.getGameProfile().getName());
    }

    @Nullable
    public ServerPlayer getPlayerByName(String name) {
        return this.server().getPlayerList().getPlayerByName(name);
    }
}
