package com.coolfreeze23.vbparity.lclient.lan;

import net.minecraft.world.level.GameType;

/**
 * Native 26.2 IntegratedServer multiplayer state, added to the 1.21.1 integrated server: the game mode and the command
 * permission for players other than the host (kept across publishing and closing, applied at once to connected players),
 * publishing on a port and closing the world again.
 */
public interface LanServer {
    GameType vbp$gameTypeForOtherPlayers();

    /** True once a game mode for other players was chosen (native gameTypeForOtherPlayers != null). */
    boolean vbp$hasGameTypeForOtherPlayers();

    void vbp$setGameTypeForOtherPlayers(GameType gameMode);

    boolean vbp$commandsAllowedForOtherPlayers();

    void vbp$setCommandsAllowedForOtherPlayers(boolean allowCommands);

    /** Native publishServer(LAN, port): false if already published or the port could not be bound. */
    boolean vbp$publish(int port);

    /** Native unpublishServer: false if the world was not published. */
    boolean vbp$unpublish();
}
