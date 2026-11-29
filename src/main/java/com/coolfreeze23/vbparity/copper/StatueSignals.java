package com.coolfreeze23.vbparity.copper;

/**
 * TBLK-152: the set-block flags of the Level#setBlock call that is changing a block right now, so the copper golem statue's
 * onRemove can follow native LevelChunk#setBlockState (affectNeighborsAfterRemoval only when flag 1 is set or a piston
 * moved the block). Direct LevelChunk#setBlockState calls outside Level#setBlock read as flags 3.
 */
public final class StatueSignals {
    private static final ThreadLocal<int[]> FLAGS = ThreadLocal.withInitial(() -> new int[] {3});
    /** GameTest probe: counts Level#updateNeighbourForOutputSignal calls while it is non-negative. */
    public static volatile int probe = -1;

    private StatueSignals() {
    }

    public static int push(int flags) {
        int[] holder = FLAGS.get();
        int previous = holder[0];
        holder[0] = flags;
        return previous;
    }

    public static void pop(int previous) {
        FLAGS.get()[0] = previous;
    }

    public static int currentFlags() {
        return FLAGS.get()[0];
    }
}
