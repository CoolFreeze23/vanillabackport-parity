package com.coolfreeze23.vbparity.vui.screen;

/** Native 26.2 AdvancementTab.tick / canScrollHorizontally / canScrollVertically on the 1.21.1 tab. */
public interface NativeAdvancementTab {
    void vbp$tick(int relativeMouseX, int relativeMouseY);

    boolean vbp$canScrollHorizontally();

    boolean vbp$canScrollVertically();
}
