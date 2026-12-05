package com.coolfreeze23.vbparity.lclient.sound;

import com.coolfreeze23.vbparity.lclient.mixin.client.GuiSubtitleAccessor;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.vclient.Switch;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractCommandBlockEditScreen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.AbstractSignEditScreen;
import net.minecraft.client.gui.screens.inventory.BookEditScreen;
import net.minecraft.client.gui.screens.inventory.BookViewScreen;
import net.minecraft.client.gui.screens.inventory.JigsawBlockEditScreen;
import net.minecraft.client.gui.screens.inventory.StructureBlockEditScreen;
import org.jetbrains.annotations.Nullable;

/**
 * Native 26.2 Hud subtitle deferral (switch native_sound_engine). Natively the subtitles are drawn last, over open
 * "in-game UI" screens (containers, signs, books, command/structure/jigsaw blocks), toasts and the debug overlay, when no
 * screen or such a screen is open; with F1 (hidden GUI) they still show over such a screen. With a menu screen (pause,
 * options) they stay a normal HUD layer under the screen, as in 1.21.1.
 */
public final class NativeSubtitles {
    /** Above toasts (z 800) and screen tooltips (z 400). */
    private static final float DEFERRED_Z = 2000.0F;

    private NativeSubtitles() {
    }

    public static boolean on() {
        return com.coolfreeze23.vbparity.lclient.LClient.soundEngine();
    }

    /** Native Screen.isInGameUi. */
    public static boolean isInGameUi(@Nullable Screen screen) {
        return screen instanceof AbstractContainerScreen<?>
            || screen instanceof AbstractSignEditScreen
            || screen instanceof BookEditScreen
            || screen instanceof BookViewScreen
            || screen instanceof AbstractCommandBlockEditScreen
            || screen instanceof JigsawBlockEditScreen
            || screen instanceof StructureBlockEditScreen
            || screen instanceof com.coolfreeze23.vbparity.vui.screen.book.NativeBookEditScreen
            || screen instanceof com.coolfreeze23.vbparity.vui.screen.book.NativeBookSignScreen;
    }

    /** The HUD layer is skipped because the subtitles are drawn deferred instead. */
    public static boolean deferHudLayer(Minecraft minecraft) {
        return on() && !minecraft.options.hideGui && (minecraft.screen == null || isInGameUi(minecraft.screen));
    }

    /** After the screen and the toasts. */
    public static void renderDeferred(GuiGraphics graphics) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!on() || minecraft.level == null || minecraft.getOverlay() != null) {
            return;
        }
        boolean draw = minecraft.options.hideGui ? isInGameUi(minecraft.screen) : minecraft.screen == null || isInGameUi(minecraft.screen);
        if (!draw) {
            return;
        }
        graphics.pose().pushPose();
        graphics.pose().translate(0.0F, 0.0F, DEFERRED_Z);
        ((GuiSubtitleAccessor) minecraft.gui).vbp$subtitleOverlay().render(graphics);
        graphics.pose().popPose();
    }
}
