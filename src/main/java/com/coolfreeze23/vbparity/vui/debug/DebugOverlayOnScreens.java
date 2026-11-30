package com.coolfreeze23.vbparity.vui.debug;

import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ScreenEvent;

/**
 * Native Gui.extractRenderState draws the debug overlay after the screen, so F3 text stays readable over inventories
 * and menus (1.21.1 draws it as a HUD layer under the screen). The Debug Options screen draws it under its own blur.
 */
@EventBusSubscriber(modid = "vbparity", value = Dist.CLIENT)
public final class DebugOverlayOnScreens {
    private DebugOverlayOnScreens() {
    }

    @SubscribeEvent
    public static void afterScreen(ScreenEvent.Render.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (!DebugEntryList.on() || event.getScreen() instanceof DebugOptionsScreen || mc.level == null || mc.getDebugOverlay() == null
            || !mc.getDebugOverlay().showDebugScreen()) {
            return;
        }
        NativeDebugOverlay.drawingOverScreen = true;
        try {
            event.getGuiGraphics().pose().pushPose();
            event.getGuiGraphics().pose().translate(0.0F, 0.0F, 400.0F);
            mc.getDebugOverlay().render(event.getGuiGraphics());
            event.getGuiGraphics().pose().popPose();
        } finally {
            NativeDebugOverlay.drawingOverScreen = false;
        }
    }
}
