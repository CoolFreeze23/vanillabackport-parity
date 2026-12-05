package com.coolfreeze23.vbparity.frender.particle;

import com.coolfreeze23.vbparity.frender.FRender;
import net.minecraft.util.RandomSource;

/**
 * FIN-RENDER-01: the current game's ParticleGroup.add. A group holds at most 16384 particles; from 12288 on a new one is
 * kept with probability ((16384 - size) / 4096)^2, drawn from the particle engine's random, and a refused particle is
 * dropped (the old ones stay). 1.21.1 always adds and lets its EvictingQueue drop the oldest instead.
 */
public final class NativeParticleCap {
    public static final int MAX_PARTICLES = 16384;
    public static final int RESERVOIR_SIZE = 4096;
    public static final int RESERVOIR_START = 12288;

    private NativeParticleCap() {
    }

    /** Whether a new particle joins a group that already holds {@code size} particles. Always true with the switch off. */
    public static boolean accept(int size, RandomSource random) {
        if (!FRender.particleCap()) {
            return true;
        }
        if (size >= MAX_PARTICLES) {
            return false;
        }
        if (size >= RESERVOIR_START) {
            float freeSpace = (MAX_PARTICLES - size) / (float) RESERVOIR_SIZE;
            return random.nextFloat() < freeSpace * freeSpace;
        }
        return true;
    }
}
