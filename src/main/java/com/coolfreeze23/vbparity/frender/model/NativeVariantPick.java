package com.coolfreeze23.vbparity.frender.model;

import com.coolfreeze23.vbparity.frender.FRender;
import net.minecraft.util.RandomSource;

/**
 * FIN-RENDER-02: the current game picks a weighted block-model variant with {@code random.nextInt(totalWeight)}
 * (WeightedList.getRandomOrThrow); 1.21.1's WeightedBakedModel uses {@code Math.abs((int) random.nextLong()) % totalWeight}.
 * Both seed the random with {@code state.getSeed(pos)}, so the two give different variants at the same position.
 */
public final class NativeVariantPick {
    private NativeVariantPick() {
    }

    /**
     * The value WeightedBakedModel reads in place of {@code random.nextLong()}: the native pick, which 1.21.1's
     * {@code Math.abs((int) value) % totalWeight} leaves unchanged since it is already below totalWeight.
     */
    public static long pick(RandomSource random, int totalWeight) {
        return random.nextInt(totalWeight);
    }

    public static boolean applies(int totalWeight) {
        return FRender.blockVariantPick() && totalWeight > 0;
    }

    /** The variant index 1.21.1 computes from the value above. */
    public static int index(long value, int totalWeight) {
        return Math.abs((int) value) % totalWeight;
    }
}
