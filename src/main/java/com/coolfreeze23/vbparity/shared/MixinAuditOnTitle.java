package com.coolfreeze23.vbparity.shared;

import com.coolfreeze23.vbparity.VBParity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ScreenEvent;

/**
 * Client half of {@link MixinAuditOnStart}: with -Dvbparity.mixinAudit=true the client applies every mixin (client ones
 * included) when the title screen first opens, logs the result, and with -Dvbparity.mixinAuditQuit=true then quits.
 */
@EventBusSubscriber(modid = VBParity.MOD_ID, value = Dist.CLIENT)
public final class MixinAuditOnTitle {
    private static boolean done;

    private MixinAuditOnTitle() {
    }

    @SubscribeEvent
    public static void onScreen(ScreenEvent.Opening event) {
        if (done || !Boolean.getBoolean("vbparity.mixinAudit") || !(event.getNewScreen() instanceof TitleScreen)) {
            return;
        }
        done = true;
        MixinAudit.run("client");
        if (Boolean.getBoolean("vbparity.mixinAuditQuit")) {
            Minecraft mc = Minecraft.getInstance();
            mc.tell(mc::stop);
        }
    }
}
