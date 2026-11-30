package com.coolfreeze23.vbparity.vui.screen;

import com.coolfreeze23.vbparity.vui.mixin.client.AbstractSelectionListAccessor;
import com.coolfreeze23.vbparity.vui.mixin.client.AbstractSliderButtonAccessor;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.OptionsList;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;
import net.minecraft.network.chat.Component;

/** Native OptionsList additions on the 1.21.1 list: section headers (variable row height) and resetOption. */
public final class NativeOptionsLists {
    private NativeOptionsLists() {
    }

    /** A row whose height differs from the list's item height (native addEntry(entry, height)). */
    public interface VariableHeight {
        int vbp$height();
    }

    /** Native OptionsList.HeaderEntry: left-aligned text at screen.width / 2 - 155, paddingTop above it. */
    public static final class HeaderEntry extends OptionsList.Entry implements VariableHeight {
        private final Screen screen;
        private final int paddingTop;
        private final StringWidget widget;

        HeaderEntry(Screen screen, int paddingTop, StringWidget widget) {
            super(List.of(widget), screen);
            this.screen = screen;
            this.paddingTop = paddingTop;
            this.widget = widget;
        }

        @Override
        public void render(GuiGraphics graphics, int index, int top, int left, int width, int height, int mouseX, int mouseY,
                           boolean hovering, float partialTick) {
            this.widget.setPosition(this.screen.width / 2 - 155, top + this.paddingTop);
            this.widget.render(graphics, mouseX, mouseY, partialTick);
        }

        @Override
        public int vbp$height() {
            return this.paddingTop + 9 + 4;
        }
    }

    /** Native OptionsList.addHeader. */
    @SuppressWarnings("unchecked")
    public static void addHeader(OptionsList list, Screen screen, Component text) {
        int lineHeight = 9;
        int paddingTop = list.children().isEmpty() ? 0 : lineHeight * 2;
        StringWidget widget = new StringWidget(text, Minecraft.getInstance().font);
        ((AbstractSelectionListAccessor<OptionsList.Entry>) list).vbp$addEntry(new HeaderEntry(screen, paddingTop, widget));
    }

    /** Native OptionsSubScreen.resetOption: show an option's new value in its existing widget. */
    public static <T> void resetOption(OptionsSubScreen screen, OptionInstance<T> option) {
        OptionsList list = ((com.coolfreeze23.vbparity.vui.mixin.client.OptionsSubScreenAccessor) screen).vbp$list();
        if (list == null) {
            return;
        }
        resetWidget(list.findOption(option), option);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static <T> void resetWidget(AbstractWidget widget, OptionInstance<T> option) {
        if (widget instanceof CycleButton cycle) {
            cycle.setValue(option.get());
        } else if (widget instanceof AbstractSliderButton slider && option.values() instanceof OptionInstance.SliderableValueSet values) {
            AbstractSliderButtonAccessor accessor = (AbstractSliderButtonAccessor) slider;
            accessor.vbp$setValue(values.toSliderValue(option.get()));
            accessor.vbp$updateMessage();
        }
    }

    public static int height(Object entry, int itemHeight) {
        return entry instanceof VariableHeight v ? v.vbp$height() : itemHeight;
    }
}
