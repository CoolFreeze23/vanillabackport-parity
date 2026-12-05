package com.coolfreeze23.vbparity.fnet.client;

import com.coolfreeze23.vbparity.shared.ParityConfig;

/**
 * FIN-CLIENTUI-01: native {@code BlockStatePredictionHandler.lastTeleportSequence}. A server teleport marks the current
 * prediction sequence; when predictions up to a sequence at or before it are ended, the block is put back without
 * moving the player to where it stood when it predicted.
 */
public final class PredictionTeleport {
    private PredictionTeleport() {
    }

    /** Implemented by {@code BlockStatePredictionHandler}. */
    public interface Handler {
        void vbp$onTeleport();
    }

    public static boolean on() {
        return ParityConfig.on(ParityConfig.NATIVE_BLOCK_PREDICTION_TELEPORT);
    }
}
