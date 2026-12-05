package com.coolfreeze23.vbparity.frender.client;

import java.util.Map;
import java.util.Queue;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleRenderType;

/**
 * The current game groups particles by ParticleRenderType too, but all quad particles (terrain, opaque, translucent and
 * lit sheets) share one group (QuadParticleGroup). Other render types keep their own group.
 */
public final class NativeParticleGroups {
    private NativeParticleGroups() {
    }

    public static boolean isQuadSheet(ParticleRenderType type) {
        return type == ParticleRenderType.TERRAIN_SHEET || type == ParticleRenderType.PARTICLE_SHEET_OPAQUE
            || type == ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT || type == ParticleRenderType.PARTICLE_SHEET_LIT;
    }

    /** Number of live particles in the native group of {@code type}. */
    public static int groupSize(Map<ParticleRenderType, Queue<Particle>> particles, ParticleRenderType type, Queue<Particle> queue) {
        if (!isQuadSheet(type)) {
            return queue.size();
        }
        return size(particles, ParticleRenderType.TERRAIN_SHEET) + size(particles, ParticleRenderType.PARTICLE_SHEET_OPAQUE)
            + size(particles, ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT) + size(particles, ParticleRenderType.PARTICLE_SHEET_LIT);
    }

    private static int size(Map<ParticleRenderType, Queue<Particle>> particles, ParticleRenderType type) {
        Queue<Particle> queue = particles.get(type);
        return queue == null ? 0 : queue.size();
    }
}
