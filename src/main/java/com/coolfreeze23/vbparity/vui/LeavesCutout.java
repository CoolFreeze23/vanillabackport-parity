package com.coolfreeze23.vbparity.vui;

/** Native LeavesBlock.cutoutLeaves (client graphics state; true on a server, where it is never read). */
public final class LeavesCutout {
    private LeavesCutout() {
    }

    public static volatile boolean cutout = true;
}
