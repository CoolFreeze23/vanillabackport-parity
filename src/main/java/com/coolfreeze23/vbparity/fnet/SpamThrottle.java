package com.coolfreeze23.vbparity.fnet;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.dedicated.DedicatedServer;

/**
 * FIN-SERVER-30: native {@code TickThrottler(20, 20 * seconds)} pairs, one for chat and one for commands. A count goes
 * up 20 per message and down 1 per tick; the sender is kicked once it reaches the threshold (unless op or the
 * singleplayer owner). A threshold of 0 never kicks: native integrated and GameTest servers return 0, dedicated
 * servers read {@code chat-spam-threshold-seconds} / {@code command-spam-threshold-seconds} (default 10).
 */
public final class SpamThrottle {
    public static final int INCREMENT_STEP = 20;

    private SpamThrottle() {
    }

    /** Implemented by {@code DedicatedServerProperties}. */
    public interface Properties {
        int vbp$chatSpamThresholdSeconds();

        int vbp$commandSpamThresholdSeconds();
    }

    /** Implemented by {@code ServerGamePacketListenerImpl}: the two native counters. */
    public interface Counters {
        int vbp$chatSpamCount();

        int vbp$commandSpamCount();
    }

    public static boolean on() {
        return ParityConfig.on(ParityConfig.NATIVE_SPAM_THROTTLE);
    }

    /** Native {@code MinecraftServer.getChatSpamThresholdSeconds} / {@code getCommandSpamThresholdSeconds}. */
    public static int thresholdSeconds(MinecraftServer server, boolean chat) {
        if (server instanceof DedicatedServer dedicated && dedicated.getProperties() instanceof Properties properties) {
            return chat ? properties.vbp$chatSpamThresholdSeconds() : properties.vbp$commandSpamThresholdSeconds();
        }
        return 0;
    }

    /** Native {@code TickThrottler.isUnderThreshold}. */
    public static boolean isUnderThreshold(int count, int threshold) {
        return threshold <= 0 || count < threshold;
    }
}
