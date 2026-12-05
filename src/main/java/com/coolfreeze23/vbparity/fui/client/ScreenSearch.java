package com.coolfreeze23.vbparity.fui.client;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import org.jetbrains.annotations.Nullable;

/** Helpers for the native search boxes added to 1.21.1 screens. */
public final class ScreenSearch {
    private ScreenSearch() {
    }

    /** Native EditBox.SEARCH_HINT_STYLE: gray italic. */
    public static final Style SEARCH_HINT_STYLE = Style.EMPTY.applyFormats(ChatFormatting.GRAY, ChatFormatting.ITALIC);

    public static Component hint(String key) {
        return Component.translatable(key).withStyle(SEARCH_HINT_STYLE);
    }

    /** The screen's first selection list (the list types are package-private in 1.21.1). */
    @Nullable
    public static ObjectSelectionList<?> findList(Screen screen) {
        for (GuiEventListener child : screen.children()) {
            if (child instanceof ObjectSelectionList<?> list) {
                return list;
            }
        }
        return null;
    }
}
