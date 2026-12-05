package com.coolfreeze23.vbparity.lclient.client;

import com.coolfreeze23.vbparity.lclient.lan.NativeLan;
import com.coolfreeze23.vbparity.lclient.mixin.client.ShareToLanScreenAccessor;
import com.coolfreeze23.vbparity.lclient.sound.NativeSoundPause;
import com.coolfreeze23.vbparity.lclient.LClient;
import com.coolfreeze23.vbparity.lclient.sound.NativeSubtitles;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.ShareToLanScreen;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPauseChangeEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

/** Client game-bus hooks of the leftover client round. */
@EventBusSubscriber(modid = "vbparity", value = Dist.CLIENT)
public final class LClientEvents {
    private LClientEvents() {
    }

    /** The exact 1.21.1 Open to LAN screen (opened by other mods or the 1.21.1 pause menu) becomes the native LAN options. */
    @SubscribeEvent
    public static void onOpening(ScreenEvent.Opening event) {
        Screen screen = event.getNewScreen();
        if (screen != null && screen.getClass() == ShareToLanScreen.class && NativeLan.on()) {
            event.setNewScreen(new MultiplayerOptionsScreen(((ShareToLanScreenAccessor) screen).vbp$lastScreen()));
        }
    }

    /** Native Hud: the subtitle layer is drawn deferred, after screens and toasts (see NativeSubtitles). */
    @SubscribeEvent
    public static void onGuiLayer(RenderGuiLayerEvent.Pre event) {
        if (VanillaGuiLayers.SUBTITLE_OVERLAY.equals(event.getName()) && NativeSubtitles.deferHudLayer(Minecraft.getInstance())) {
            event.setCanceled(true);
        }
    }

    /** Native Minecraft.runTick: sounds pause whenever the game becomes paused. */
    @SubscribeEvent
    public static void onPauseChange(ClientPauseChangeEvent.Post event) {
        if (event.isPaused() && LClient.soundEngine()) {
            NativeSoundPause.onPaused(Minecraft.getInstance());
        }
    }
}
