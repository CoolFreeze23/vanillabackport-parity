package com.coolfreeze23.vbparity.vui.menu;

import com.coolfreeze23.vbparity.vui.mixin.menu.PrimaryLevelDataAccessor;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.storage.PrimaryLevelData;

/**
 * Native 26.2 WorldData.setAllowCommands + IntegratedServer.setWorldAllowCommands (World Options → Allow Cheats): the
 * saved world setting changes, and every player's permission level and command tree are sent again.
 */
public final class NativeWorldSettings {
    private NativeWorldSettings() {
    }

    public static boolean setAllowCommands(MinecraftServer server, boolean allowCommands) {
        if (!(server.getWorldData() instanceof PrimaryLevelData data)) {
            return false;
        }
        PrimaryLevelDataAccessor access = (PrimaryLevelDataAccessor) data;
        LevelSettings s = access.vbp$settings();
        access.vbp$setSettings(new LevelSettings(s.levelName(), s.gameType(), s.hardcore(), s.difficulty(), allowCommands, s.gameRules(),
            s.getDataConfiguration(), s.getLifecycle()));
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            server.getPlayerList().sendPlayerPermissionLevel(player);
        }
        return true;
    }
}
