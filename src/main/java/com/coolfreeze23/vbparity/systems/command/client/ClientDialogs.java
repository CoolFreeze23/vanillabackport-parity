package com.coolfreeze23.vbparity.systems.command.client;

import com.coolfreeze23.vbparity.VBParity;
import com.coolfreeze23.vbparity.rem.client.DialogWarningScreen;
import com.coolfreeze23.vbparity.systems.command.dialog.Dialog;
import com.coolfreeze23.vbparity.systems.command.dialog.DialogNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.Tag;

/** Client side of the dialog payloads (native {@code ClientCommonPacketListenerImpl.showDialog / clearDialog}). */
public final class ClientDialogs {
    private ClientDialogs() {
    }

    public static void show(Tag encoded) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.getConnection() == null) {
            return;
        }
        Dialog dialog = DialogNetwork.decode(encoded, minecraft.getConnection().registryAccess())
            .resultOrPartial(error -> VBParity.LOG.warn("Failed to show dialog: {}", error)).orElse(null);
        if (dialog != null) {
            show(dialog, minecraft.screen);
        }
    }

    /**
     * Native {@code showDialog(dialog, activeScreen)}: a dialog replaces the current dialog and returns to what was under
     * it; while the custom-screen note is open, the new dialog becomes the screen its Back button returns to.
     */
    public static void show(Dialog dialog, Screen activeScreen) {
        if (activeScreen instanceof DialogWarningScreen warning) {
            Screen hidden = warning.returnScreen();
            Screen previousScreen = hidden instanceof DialogScreen hiddenDialog ? hiddenDialog.previousScreen() : hidden;
            warning.updateReturnScreen(new DialogScreen(previousScreen, dialog));
            return;
        }
        Screen previousScreen;
        if (activeScreen instanceof DialogScreen existing) {
            previousScreen = existing.previousScreen();
        } else if (activeScreen instanceof DialogScreen.WaitingForResponseScreen waiting) {
            previousScreen = waiting.previousScreen();
        } else {
            previousScreen = activeScreen;
        }
        Minecraft.getInstance().setScreen(new DialogScreen(previousScreen, dialog));
    }

    public static void clear() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.screen instanceof DialogWarningScreen warning) {
            if (warning.returnScreen() instanceof DialogScreen dialog) {
                warning.updateReturnScreen(dialog.previousScreen());
            }
        } else if (minecraft.screen instanceof DialogScreen dialog) {
            minecraft.setScreen(dialog.previousScreen());
        }
    }
}
