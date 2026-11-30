package com.coolfreeze23.vbparity.vclient;

import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

/**
 * CL-13: native FramerateLimitTracker with the default "AFK" inactivity limit: 10 FPS while the window is minimised,
 * at most 30 FPS after a minute without input and 10 FPS after ten minutes, 60 FPS in menus outside a world.
 * Input times are reported by the keyboard and mouse handler mixins at the same places native reports them.
 */
public final class NativeFramerate {
    private NativeFramerate() {
    }

    private static long latestInputTime;

    public static void onInputReceived() {
        latestInputTime = Util.getMillis();
    }

    public static int framerateLimit(Minecraft mc, int optionLimit) {
        // 1.21.1 has no iconify callback; ask GLFW (native Window.onIconify keeps the same flag).
        if (GLFW.glfwGetWindowAttrib(mc.getWindow().getWindow(), GLFW.GLFW_ICONIFIED) != 0) {
            return 10;
        }
        // Native InactivityFpsLimit: the AFK limits apply only with "AFK" (the default); "Minimized" keeps the iconified cap.
        if (com.coolfreeze23.vbparity.vui.NativeOptions.afkLimit()) {
            long afk = Util.getMillis() - latestInputTime;
            if (afk > 600000L) {
                return 10;
            }
            if (afk > 60000L) {
                return Math.min(optionLimit, 30);
            }
        }
        return mc.level != null || mc.screen == null && mc.getOverlay() == null ? optionLimit : 60;
    }
}
