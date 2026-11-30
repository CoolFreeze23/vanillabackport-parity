package com.coolfreeze23.vbparity.vclient;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

/**
 * CL-13: native cursor shapes (com.mojang.blaze3d.platform.cursor.CursorTypes, Window.selectCursor). Widgets request a
 * shape while they are drawn; the request made last in a frame is applied once at the end of the frame, and a frame
 * without a request goes back to the default arrow, as native GuiGraphicsExtractor.applyCursor does. Shapes GLFW
 * can't create fall back to the default cursor, like native {@code createStandardCursor}.
 */
public final class NativeCursor {
    private NativeCursor() {
    }

    public static final int DEFAULT = 0;
    public static final int IBEAM = 0x36002;
    public static final int POINTING_HAND = 0x36004;
    public static final int RESIZE_EW = 0x36005;
    public static final int RESIZE_NS = 0x36006;
    public static final int RESIZE_ALL = 0x36009;
    public static final int NOT_ALLOWED = 0x3600A;

    private static final int[] SHAPES = {IBEAM, POINTING_HAND, RESIZE_EW, RESIZE_NS, RESIZE_ALL, NOT_ALLOWED};
    private static final long[] HANDLES = new long[SHAPES.length];
    private static boolean created;
    private static int pending = DEFAULT;
    private static int current = DEFAULT;

    public static void request(int shape) {
        pending = shape;
    }

    public static void beginFrame() {
        pending = DEFAULT;
    }

    public static void endFrame() {
        int shape = ParityConfig.NATIVE_CURSOR_SHAPES.get() && com.coolfreeze23.vbparity.vui.NativeOptions.allowCursorChanges() ? pending : DEFAULT;
        if (shape == current) {
            return;
        }
        RenderSystem.assertOnRenderThread();
        long handle = handle(shape);
        current = shape;
        GLFW.glfwSetCursor(Minecraft.getInstance().getWindow().getWindow(), handle);
    }

    private static long handle(int shape) {
        if (shape == DEFAULT) {
            return 0L;
        }
        if (!created) {
            created = true;
            for (int i = 0; i < SHAPES.length; i++) {
                HANDLES[i] = GLFW.glfwCreateStandardCursor(SHAPES[i]);
            }
        }
        for (int i = 0; i < SHAPES.length; i++) {
            if (SHAPES[i] == shape) {
                return HANDLES[i];
            }
        }
        return 0L;
    }
}
