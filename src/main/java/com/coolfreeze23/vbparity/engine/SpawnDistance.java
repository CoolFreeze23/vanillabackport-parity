package com.coolfreeze23.vbparity.engine;

import it.unimi.dsi.fastutil.longs.Long2ByteMap;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import net.minecraft.server.level.DistanceManager;

/**
 * ENG-A06: native {@code DistanceManager.hasPlayersNearby} returns a TriState from the natural-spawn chunk tracker's
 * Chebyshev chunk distance to the nearest (non-skipped) player: TRUE within {@code INSCRIBED_SQUARE_SPAWN_DISTANCE_CHUNK}
 * (floor(8 / sqrt 2) = 5), FALSE beyond 8, DEFAULT (per-player check) in between.
 */
public final class SpawnDistance {
    public static final int INSCRIBED_SQUARE_SPAWN_DISTANCE_CHUNK = 5;
    private static Field counter;
    private static Field chunks;
    private static Method runAllUpdates;

    private SpawnDistance() {
    }

    /** The tracker's chunk distance (10 when no player is within 8 chunks). */
    public static int distance(DistanceManager manager, long chunk) {
        try {
            if (counter == null) {
                Field f = DistanceManager.class.getDeclaredField("naturalSpawnChunkCounter");
                f.setAccessible(true);
                Class<?> type = f.getType();
                Field c = type.getDeclaredField("chunks");
                c.setAccessible(true);
                Method m = type.getDeclaredMethod("runAllUpdates");
                m.setAccessible(true);
                chunks = c;
                runAllUpdates = m;
                counter = f;
            }
            Object tracker = counter.get(manager);
            runAllUpdates.invoke(tracker);
            return ((Long2ByteMap) chunks.get(tracker)).get(chunk);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("natural spawn chunk tracker not found", e);
        }
    }
}
