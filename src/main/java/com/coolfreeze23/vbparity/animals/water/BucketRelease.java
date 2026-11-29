package com.coolfreeze23.vbparity.animals.water;

/** PAS-GW-15: set while a bucket releases its mob, so EntityType.create skips its early ambient sound. */
public final class BucketRelease {
    public static final ThreadLocal<Boolean> RELEASING = ThreadLocal.withInitial(() -> false);

    private BucketRelease() {
    }
}
