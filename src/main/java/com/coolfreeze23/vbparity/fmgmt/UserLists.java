package com.coolfreeze23.vbparity.fmgmt;

import com.coolfreeze23.vbparity.fmgmt.mixin.StoredUserEntryInvoker;
import com.coolfreeze23.vbparity.fmgmt.mixin.StoredUserListAccessor;
import com.google.common.collect.Lists;
import com.mojang.authlib.GameProfile;
import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.util.ArrayList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.StoredUserEntry;
import net.minecraft.server.players.StoredUserList;
import net.minecraft.server.players.UserWhiteList;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

/** Access to the 1.21.1 user lists (ops, bans, ip bans, allowlist) the current game's management API needs. */
public final class UserLists {
    private static final Logger LOGGER = LogUtils.getLogger();

    private UserLists() {
    }

    @Nullable
    @SuppressWarnings("unchecked")
    public static <K> K user(StoredUserEntry<K> entry) {
        return (K) ((StoredUserEntryInvoker) entry).vbp$getUser();
    }

    @Nullable
    public static NameAndId nameAndId(@Nullable GameProfile profile) {
        return profile == null ? null : new NameAndId(profile);
    }

    @SuppressWarnings("unchecked")
    public static <K> boolean contains(StoredUserList<K, ?> list, K user) {
        return ((StoredUserListAccessor<K>) list).vbp$contains(user);
    }

    /**
     * The current game's {@code StoredUserList.clear}: each entry is reported as removed (the lists' removal
     * notifications), then the list is emptied and saved once.
     */
    public static <K, V extends StoredUserEntry<K>> void clear(StoredUserList<K, V> list) {
        for (V entry : new ArrayList<>(list.getEntries())) {
            if (user(entry) != null) {
                ManagementHooks.onRemoved(list, user(entry), entry);
            }
        }
        ((StoredUserListAccessor<?>) list).vbp$map().clear();
        try {
            list.save();
        } catch (IOException e) {
            LOGGER.warn("Could not save the list after removing a user.", e);
        }
    }

    /** The current game's {@code MinecraftServer.kickUnlistedPlayers}: enforced and in use, everyone not on the allowlist. */
    public static void kickUnlistedPlayers(MinecraftServer server) {
        if (server.isEnforceWhitelist() && server.getPlayerList().isUsingWhitelist()) {
            UserWhiteList whiteList = server.getPlayerList().getWhiteList();
            for (ServerPlayer player : Lists.newArrayList(server.getPlayerList().getPlayers())) {
                if (!contains(whiteList, player.getGameProfile())) {
                    player.connection.disconnect(Component.translatable("multiplayer.disconnect.not_whitelisted"));
                }
            }
        }
    }
}
