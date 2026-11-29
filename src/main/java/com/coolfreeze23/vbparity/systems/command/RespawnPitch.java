package com.coolfreeze23.vbparity.systems.command;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

/**
 * SYS-25: the pitch of a player's spawn point (native {@code ServerPlayer.RespawnConfig.respawnData().pitch()}). Saved as
 * {@code SpawnPitch} next to the 1.21.1 {@code SpawnAngle}; it is used when the player respawns at a forced spawn point
 * (as native, beds and respawn anchors always give pitch 0).
 */
public final class RespawnPitch {
    private static final ThreadLocal<Float> PENDING = new ThreadLocal<>();

    private RespawnPitch() {
    }

    public interface Holder {
        float vbp$respawnPitch();

        void vbp$setRespawnPitch(float pitch);
    }

    public static float get(ServerPlayer player) {
        return ParityConfig.NATIVE_SPAWN_ROTATION.get() ? ((Holder) player).vbp$respawnPitch() : 0.0F;
    }

    /** setRespawnPosition with a pitch (the 1.21.1 method has none; the mixin picks this pitch up). */
    public static void setRespawnPosition(ServerPlayer player, ResourceKey<Level> dimension, BlockPos pos, float yaw, float pitch,
                                          boolean forced, boolean sendMessage) {
        PENDING.set(pitch);
        try {
            player.setRespawnPosition(dimension, pos, yaw, forced, sendMessage);
        } finally {
            PENDING.remove();
        }
    }

    /** The pitch for a setRespawnPosition call in progress: the command's, or 0 (beds, anchors, other callers). */
    public static float takePending() {
        Float pitch = PENDING.get();
        return pitch != null ? pitch : 0.0F;
    }

    public static void setPending(float pitch) {
        PENDING.set(pitch);
    }

    public static void clearPending() {
        PENDING.remove();
    }
}
