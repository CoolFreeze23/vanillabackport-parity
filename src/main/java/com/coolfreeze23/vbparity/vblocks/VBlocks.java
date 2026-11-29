package com.coolfreeze23.vbparity.vblocks;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Shared state and helpers for the native block slice (vanilla-blocks, VBLK-*). */
public final class VBlocks {
    /** Set while ServerChunkCache runs the native random-tick pass, so tickChunk skips its thunder section (VBLK-F01). */
    public static final ThreadLocal<Boolean> RANDOM_TICK_PASS = ThreadLocal.withInitial(() -> false);
    /** Set while an entity's movement path visits a block whose native inside shape it crossed (VBLK-X01). */
    public static final ThreadLocal<Boolean> PATH_VISIT = ThreadLocal.withInitial(() -> false);
    /** The native isPrecise flag of the current path visit (VBLK-X01; read by the bubble column). */
    public static final ThreadLocal<Boolean> PATH_PRECISE = ThreadLocal.withInitial(() -> true);

    private VBlocks() {
    }

    /** A switch read that is safe before the config has loaded (block registration, static init): off until then. */
    public static boolean on(net.neoforged.neoforge.common.ModConfigSpec.BooleanValue sw) {
        return com.coolfreeze23.vbparity.shared.ParityConfig.SPEC.isLoaded() && sw.get();
    }

    /**
     * Native ServerPlayer.getLastClientMoveIntent(): +-1 per pressed axis (left/forward), normalised when longer than 1,
     * rotated by the player's yaw (Entity.getInputVector with speed 1). 1.21.1 keeps the last input as xxa/zza
     * (ServerPlayer.setPlayerInput, scaled by 0.3 while sneaking), so the sign of each is the key state.
     */
    public static Vec3 moveIntent(ServerPlayer player) {
        float left = Math.signum(player.xxa);
        float forward = Math.signum(player.zza);
        Vec3 input = new Vec3(left, 0.0, forward);
        double lengthSqr = input.lengthSqr();
        if (lengthSqr < 1.0E-7) {
            return Vec3.ZERO;
        }
        Vec3 scaled = lengthSqr > 1.0 ? input.normalize() : input;
        float sin = Mth.sin(player.getYRot() * (float) (Math.PI / 180.0));
        float cos = Mth.cos(player.getYRot() * (float) (Math.PI / 180.0));
        return new Vec3(scaled.x * cos - scaled.z * sin, scaled.y, scaled.z * cos + scaled.x * sin);
    }
}
