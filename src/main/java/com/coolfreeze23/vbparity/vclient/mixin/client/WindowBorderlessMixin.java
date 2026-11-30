package com.coolfreeze23.vbparity.vclient.mixin.client;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.mojang.blaze3d.platform.Monitor;
import com.mojang.blaze3d.platform.ScreenManager;
import com.mojang.blaze3d.platform.VideoMode;
import com.mojang.blaze3d.platform.Window;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * CL-13: native default {@code exclusiveFullscreen = false}. 26.2 asks its own GLFW build for a "soft" fullscreen
 * (window hint 0x20010, which the GLFW shipped with 1.21.1 doesn't know); the visible result is a borderless window
 * covering the monitor at its current video mode, with no display-mode switch. That is what this does: the window
 * becomes undecorated and is placed over the monitor instead of being handed to it. Leaving fullscreen restores the
 * decoration and lets 1.21.1 restore the windowed size and position.
 */
@Mixin(Window.class)
public abstract class WindowBorderlessMixin {
    @Shadow
    @Final
    private long window;
    @Shadow
    @Final
    private ScreenManager screenManager;
    @Shadow
    private boolean fullscreen;
    @Shadow
    private int windowedX;
    @Shadow
    private int windowedY;
    @Shadow
    private int windowedWidth;
    @Shadow
    private int windowedHeight;
    @Shadow
    private int x;
    @Shadow
    private int y;
    @Shadow
    private int width;
    @Shadow
    private int height;
    @Unique
    private boolean vbp$borderless;

    @Inject(method = "setMode", at = @At("HEAD"), cancellable = true)
    private void vbp$borderlessFullscreen(CallbackInfo ci) {
        if (!this.fullscreen) {
            if (this.vbp$borderless) {
                this.vbp$borderless = false;
                GLFW.glfwSetWindowAttrib(this.window, GLFW.GLFW_DECORATED, GLFW.GLFW_TRUE);
            }
            return;
        }
        if (!ParityConfig.NATIVE_BORDERLESS_FULLSCREEN.get()
            || com.coolfreeze23.vbparity.vui.NativeOptions.on() && com.coolfreeze23.vbparity.vui.NativeOptions.exclusiveFullscreenFromStartup) {
            return; // native "Exclusive Fullscreen" (read at startup): 1.21.1's exclusive mode
        }
        Monitor monitor = this.screenManager.findBestMonitor((Window) (Object) this);
        if (monitor == null) {
            return; // 1.21.1 logs and falls back to windowed
        }
        ci.cancel();
        boolean exclusiveNow = GLFW.glfwGetWindowMonitor(this.window) != 0L;
        if (!this.vbp$borderless && !exclusiveNow) {
            this.windowedX = this.x;
            this.windowedY = this.y;
            this.windowedWidth = this.width;
            this.windowedHeight = this.height;
        }
        VideoMode mode = monitor.getCurrentMode();
        this.vbp$borderless = true;
        this.x = monitor.getX();
        this.y = monitor.getY();
        this.width = mode.getWidth();
        this.height = mode.getHeight();
        GLFW.glfwSetWindowAttrib(this.window, GLFW.GLFW_DECORATED, GLFW.GLFW_FALSE);
        GLFW.glfwSetWindowMonitor(this.window, 0L, this.x, this.y, this.width, this.height, GLFW.GLFW_DONT_CARE);
    }
}
