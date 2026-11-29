package com.coolfreeze23.vbparity.systems.core;

import com.coolfreeze23.vbparity.VBParity;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.systems.core.mixin.MinecraftServerAccessor;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.dedicated.DedicatedServer;

/**
 * SYS-05: the current game's {@code MinecraftServer.tickServer} pause. On a dedicated server with
 * {@code pause-when-empty-seconds} above 0 (default 60): while no player is online and the tick rate is not sprinting, an
 * empty-tick counter runs; once it reaches seconds x 20 the server logs "Server empty for N seconds, pausing" and saves
 * once, and from then on each tick only ticks the network connection (no levels, functions or autosaves) until a player
 * joins.
 */
public final class PauseWhenEmpty {
    /** The server's empty-tick counter (native {@code emptyTicks}). */
    public interface Host {
        int vbp$emptyTicks();

        void vbp$setEmptyTicks(int ticks);
    }

    /** Per-server-properties value of {@code pause-when-empty-seconds}. */
    public interface Properties {
        int vbp$pauseWhenEmptySeconds();
    }

    public enum Outcome {
        RUN,
        /** The tick on which the server pauses: log and save, then tick only the connection. */
        PAUSE_NOW,
        PAUSED
    }

    private PauseWhenEmpty() {
    }

    public static int seconds(MinecraftServer server) {
        if (server instanceof DedicatedServer dedicated && dedicated.getProperties() instanceof Properties properties) {
            return properties.vbp$pauseWhenEmptySeconds();
        }
        return 0;
    }

    /** The counting part of the native pause, shared by the real tick and the tests. */
    public static Outcome evaluate(Host host, int seconds, int playerCount, boolean sprinting) {
        int threshold = seconds * 20;
        if (threshold <= 0) {
            return Outcome.RUN;
        }
        if (playerCount == 0 && !sprinting) {
            host.vbp$setEmptyTicks(host.vbp$emptyTicks() + 1);
        } else {
            host.vbp$setEmptyTicks(0);
        }
        int empty = host.vbp$emptyTicks();
        if (empty >= threshold) {
            return empty == threshold ? Outcome.PAUSE_NOW : Outcome.PAUSED;
        }
        return Outcome.RUN;
    }

    /** Returns true when the tick was handled as a paused tick (the caller then skips the rest of {@code tickServer}). */
    public static boolean tick(MinecraftServer server, int seconds) {
        if (!com.coolfreeze23.vbparity.systems.core.Sw.on(ParityConfig.NATIVE_PAUSE_WHEN_EMPTY)) {
            return false;
        }
        Outcome outcome = evaluate((Host) server, seconds, server.getPlayerList().getPlayerCount(), server.tickRateManager().isSprinting());
        if (outcome == Outcome.RUN) {
            return false;
        }
        if (outcome == Outcome.PAUSE_NOW) {
            VBParity.LOG.info("Server empty for {} seconds, pausing", seconds);
            autoSave(server);
        }
        server.getConnection().tick();
        return true;
    }

    private static void autoSave(MinecraftServer server) {
        MinecraftServerAccessor accessor = (MinecraftServerAccessor) server;
        accessor.vbp$setTicksUntilAutosave(accessor.vbp$computeNextAutosaveInterval());
        server.saveEverything(true, false, false);
    }
}
