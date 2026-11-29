package com.coolfreeze23.vbparity.systems.core;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * SYS-04: native {@code ServerLevel.canSpreadFireAround}: {@code fire_spread_radius_around_player == -1} or a non-spectator
 * player of this level closer than the radius (3D distance to the block's lower corner, strictly less).
 */
public final class FireSpread {
    private FireSpread() {
    }

    public static boolean canSpreadFireAround(Level level, BlockPos pos) {
        if (!(level instanceof ServerLevel server) || !com.coolfreeze23.vbparity.systems.core.Sw.on(ParityConfig.NATIVE_FIRE_SPREAD_RADIUS)) {
            return true;
        }
        int radius = NativeRules.fireSpreadRadius(server.getGameRules());
        if (radius == -1) {
            return true;
        }
        Vec3 target = Vec3.atLowerCornerOf(pos);
        for (ServerPlayer player : server.players()) {
            if (!player.isSpectator() && player.position().distanceTo(target) < radius) {
                return true;
            }
        }
        return false;
    }
}
