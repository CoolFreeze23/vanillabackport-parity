package com.coolfreeze23.vbparity.vui.screen;

import com.coolfreeze23.vbparity.vui.NativeOptions;
import com.coolfreeze23.vbparity.vui.mixin.client.OptionsSubScreenAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.AccessibilityOptionsScreen;
import net.minecraft.client.gui.screens.options.ChatOptionsScreen;
import net.minecraft.client.gui.screens.options.MouseSettingsScreen;
import net.minecraft.client.gui.screens.options.OnlineOptionsScreen;
import net.minecraft.client.gui.screens.options.VideoSettingsScreen;
import net.minecraft.client.gui.screens.options.controls.ControlsScreen;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ScreenEvent;

/**
 * Opens the native option screens instead of the exact 1.21.1 classes (subclasses from other mods are left alone).
 * Done with the screen-opening event rather than mixins into the screens' private static option lists, so other mods'
 * mixins into those screens keep applying to the 1.21.1 screens when the switch is off.
 */
@EventBusSubscriber(modid = "vbparity", value = Dist.CLIENT)
public final class NativeScreenSwaps {
    private NativeScreenSwaps() {
    }

    @SubscribeEvent
    public static void onOpening(ScreenEvent.Opening event) {
        Screen opening = event.getNewScreen();
        if (opening != null && opening.getClass() == net.minecraft.client.gui.screens.inventory.BookEditScreen.class && NativeScreens.on()) {
            // Native 26.2 book editor (MultiLineEditBox page + separate signing screen).
            var access = (com.coolfreeze23.vbparity.vui.mixin.client.access.BookEditScreenAccessor) opening;
            var book = access.vbp$book();
            event.setNewScreen(new com.coolfreeze23.vbparity.vui.screen.book.NativeBookEditScreen(access.vbp$owner(), book, access.vbp$hand(),
                book.getOrDefault(net.minecraft.core.component.DataComponents.WRITABLE_BOOK_CONTENT,
                    net.minecraft.world.item.component.WritableBookContent.EMPTY)));
            return;
        }
        if (!NativeOptions.on()) {
            return;
        }
        Screen screen = event.getNewScreen();
        if (screen == null) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        Options options = mc.options;
        Class<?> type = screen.getClass();
        Screen replacement = null;
        if (type == VideoSettingsScreen.class) {
            replacement = new NativeOptionScreens.Video(last(screen), mc, options);
        } else if (type == AccessibilityOptionsScreen.class) {
            replacement = new NativeOptionScreens.Accessibility(last(screen), options);
        } else if (type == ChatOptionsScreen.class) {
            replacement = new NativeOptionScreens.Chat(last(screen), options);
        } else if (type == MouseSettingsScreen.class) {
            replacement = new NativeOptionScreens.Mouse(last(screen), options);
        } else if (type == ControlsScreen.class) {
            replacement = new NativeOptionScreens.Controls(last(screen), options);
        } else if (type == OnlineOptionsScreen.class) {
            replacement = new NativeOptionScreens.Online(last(screen), options);
        }
        if (replacement != null) {
            event.setNewScreen(replacement);
        }
    }

    private static Screen last(Screen screen) {
        return ((OptionsSubScreenAccessor) screen).vbp$lastScreen();
    }
}
