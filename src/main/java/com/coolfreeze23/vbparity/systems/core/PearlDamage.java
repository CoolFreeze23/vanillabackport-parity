package com.coolfreeze23.vbparity.systems.core;

/**
 * SYS-13 (b): natively the ender pearl landing hurts with the {@code ender_pearl} damage type, which is the one damage a
 * dimension change does not block. 1.21.1 hurts with fall damage (same message, same tags), so the landing hurt is
 * marked here while it runs.
 */
public final class PearlDamage {
    private static final ThreadLocal<Boolean> ACTIVE = ThreadLocal.withInitial(() -> false);

    private PearlDamage() {
    }

    public static boolean active() {
        return ACTIVE.get();
    }

    public static void run(Runnable hurt) {
        boolean previous = ACTIVE.get();
        ACTIVE.set(true);
        try {
            hurt.run();
        } finally {
            ACTIVE.set(previous);
        }
    }
}
