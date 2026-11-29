package com.coolfreeze23.vbparity.vworld;

/** Added to LargeDripstoneFeature.WindOffsetter: the native lean limit. */
public interface WindOffsetterAccess {
    /** Set by LargeDripstoneFeature.place right before it builds the wind; taken (and cleared) by the constructor. */
    ThreadLocal<Integer> NEXT_MAX_OFFSET = new ThreadLocal<>();

    void vbp$setMaxOffset(int maxOffset);
}
