package com.coolfreeze23.vbparity.rem.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.WidgetSprites;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.apache.commons.lang3.mutable.MutableObject;
import org.jetbrains.annotations.Nullable;

/**
 * Native 26.2 {@code DialogScreen.WarningScreen} and the warning button every dialog shows next to its title: a note
 * that the screen comes from the server, with Disconnect (Save and Quit to Title in single player) and Back. A dialog
 * the server shows while this note is open becomes the screen Back returns to.
 */
public class DialogWarningScreen extends ConfirmScreen {
    public static final Component DISCONNECT = Component.translatable("menu.custom_screen_info.disconnect");
    public static final int WARNING_BUTTON_SIZE = 20;
    private static final WidgetSprites WARNING_BUTTON_SPRITES = new WidgetSprites(
        ResourceLocation.withDefaultNamespace("dialog/warning_button"),
        ResourceLocation.withDefaultNamespace("dialog/warning_button_disabled"),
        ResourceLocation.withDefaultNamespace("dialog/warning_button_highlighted"));

    private final MutableObject<Screen> returnScreen;

    public static Screen create(Minecraft minecraft, Screen returnScreen) {
        return new DialogWarningScreen(minecraft, new MutableObject<>(returnScreen));
    }

    private DialogWarningScreen(Minecraft minecraft, MutableObject<Screen> returnScreen) {
        super(disconnect -> {
            if (disconnect) {
                disconnect(minecraft);
            } else {
                minecraft.setScreen(returnScreen.getValue());
            }
        },
            Component.translatable("menu.custom_screen_info.title"),
            Component.translatable("menu.custom_screen_info.contents"),
            minecraft.isLocalServer() ? Component.translatable("menu.returnToMenu") : CommonComponents.GUI_DISCONNECT,
            CommonComponents.GUI_BACK);
        this.returnScreen = returnScreen;
    }

    /** Native DialogConnectionAccess.disconnect: close the connection with "Custom screen rejected". */
    private static void disconnect(Minecraft minecraft) {
        ClientPacketListener connection = minecraft.getConnection();
        if (connection != null) {
            connection.getConnection().disconnect(DISCONNECT);
            connection.getConnection().handleDisconnection();
        }
    }

    @Nullable
    public Screen returnScreen() {
        return this.returnScreen.getValue();
    }

    public void updateReturnScreen(@Nullable Screen screen) {
        this.returnScreen.setValue(screen);
    }

    /** The native warning button (20x20, tooltip, narration) that opens this note over the given dialog. */
    public static Button createButton(Minecraft minecraft, Screen dialog) {
        ImageButton button = new ImageButton(0, 0, WARNING_BUTTON_SIZE, WARNING_BUTTON_SIZE, WARNING_BUTTON_SPRITES,
            b -> minecraft.setScreen(create(minecraft, dialog)), Component.translatable("menu.custom_screen_info.button_narration"));
        button.setTooltip(Tooltip.create(Component.translatable("menu.custom_screen_info.tooltip")));
        return button;
    }
}
