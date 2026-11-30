package com.coolfreeze23.vbparity.vui.screen;

import com.mojang.blaze3d.systems.RenderSystem;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.WidgetSprites;
import net.minecraft.client.gui.components.events.AbstractContainerEventHandler;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

/**
 * Native 26.2 MenuTabBar + MenuTabButton (used by the statistics screen): tab buttons 24 px high across
 * min(400, width) - 28 px, centred, with the header separator either side; the selected tab shows the menu background
 * and an underline, its label sits 3 px higher. Ctrl+Tab / Ctrl+Shift+Tab / Ctrl+1..9 switch tabs.
 */
public class MenuTabBar extends AbstractContainerEventHandler implements Renderable, NarratableEntry {
    public static final int HEIGHT = 24;
    private final List<TabButton> buttons = new ArrayList<>();
    private final IntConsumer onSelect;
    private int width;
    private int selected = -1;

    public MenuTabBar(List<Component> titles, IntConsumer onSelect) {
        this.onSelect = onSelect;
        for (int i = 0; i < titles.size(); i++) {
            this.buttons.add(new TabButton(this, i, titles.get(i)));
        }
    }

    public void setTabActiveState(int index, boolean active) {
        this.buttons.get(index).active = active;
    }

    public void setTabTooltip(int index, @Nullable Tooltip tooltip) {
        this.buttons.get(index).setTooltip(tooltip);
    }

    public int selected() {
        return this.selected;
    }

    public void selectTab(int index, boolean playClickSound) {
        if (playClickSound) {
            this.buttons.get(index).playDownSound(Minecraft.getInstance().getSoundManager());
        }
        this.selected = index;
        this.onSelect.accept(index);
    }

    public void arrangeElements(int width) {
        this.width = width;
        int tabsWidth = Math.min(400, width) - 28;
        int tabWidth = Mth.roundToward(tabsWidth / this.buttons.size(), 2);
        int x = Mth.roundToward((width - tabsWidth) / 2, 2);
        for (TabButton button : this.buttons) {
            button.setWidth(tabWidth);
            button.setHeight(HEIGHT);
            button.setPosition(x, 0);
            x += tabWidth;
        }
    }

    public int bottom() {
        return HEIGHT;
    }

    public List<TabButton> buttons() {
        return this.buttons;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        RenderSystem.enableBlend();
        graphics.blit(Screen.HEADER_SEPARATOR, 0, HEIGHT - 2, 0.0F, 0.0F, this.buttons.get(0).getX(), 2, 32, 2);
        int afterLastTab = this.buttons.get(this.buttons.size() - 1).getRight();
        graphics.blit(Screen.HEADER_SEPARATOR, afterLastTab, HEIGHT - 2, 0.0F, 0.0F, this.width, 2, 32, 2);
        RenderSystem.disableBlend();
        for (TabButton button : this.buttons) {
            button.render(graphics, mouseX, mouseY, partialTick);
        }
    }

    /** Native TabNavigationBar.keyPressed. */
    public boolean keyPressed(int keyCode) {
        if (Screen.hasControlDown()) {
            int next = -1;
            if (keyCode >= 49 && keyCode <= 57) {
                next = keyCode - 49;
            } else if (keyCode == 258 && this.selected != -1) {
                next = Math.floorMod(Screen.hasShiftDown() ? this.selected - 1 : this.selected + 1, this.buttons.size());
            }
            if (next != -1) {
                int index = Mth.clamp(next, 0, this.buttons.size() - 1);
                if (this.buttons.get(index).active) {
                    this.selectTab(index, true);
                }
                return true;
            }
        }
        return false;
    }

    @Override
    public List<? extends GuiEventListener> children() {
        return this.buttons;
    }

    @Override
    public NarrationPriority narrationPriority() {
        return this.buttons.stream().map(AbstractButton::narrationPriority).max(Enum::compareTo).orElse(NarrationPriority.NONE);
    }

    @Override
    public void updateNarration(NarrationElementOutput output) {
        if (this.selected >= 0) {
            this.buttons.get(this.selected).updateNarration(output.nest());
        }
    }

    /** Native MenuTabBar.MenuTabButton. */
    public static class TabButton extends AbstractButton {
        private static final WidgetSprites SPRITES = new WidgetSprites(
            ResourceLocation.withDefaultNamespace("widget/tab_selected"),
            ResourceLocation.withDefaultNamespace("widget/tab"),
            ResourceLocation.withDefaultNamespace("widget/tab_selected_highlighted"),
            ResourceLocation.withDefaultNamespace("widget/tab_highlighted"));
        private final MenuTabBar bar;
        private final int index;

        TabButton(MenuTabBar bar, int index, Component title) {
            super(0, 0, 0, HEIGHT, title);
            this.bar = bar;
            this.index = index;
        }

        public boolean isSelected() {
            return this.bar.selected == this.index;
        }

        @Override
        public void onPress() {
            if (!this.isSelected()) {
                this.bar.selectTab(this.index, false);
            }
        }

        @Override
        protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            RenderSystem.enableBlend();
            graphics.blitSprite(SPRITES.get(this.isSelected(), this.isHoveredOrFocused()), this.getX(), this.getY(), this.width, this.height);
            RenderSystem.disableBlend();
            Font font = Minecraft.getInstance().font;
            int color = this.active ? -1 : -6250336;
            if (this.isSelected()) {
                Screen.renderMenuBackgroundTexture(graphics, Screen.MENU_BACKGROUND, this.getX() + 2, this.getY() + 2, 0.0F, 0.0F,
                    this.getWidth() - 4, this.getHeight() - 2);
                int underline = Math.min(font.width(this.getMessage()), this.getWidth() - 4);
                int left = this.getX() + (this.getWidth() - underline) / 2;
                int top = this.getY() + this.getHeight() - 2;
                graphics.fill(left, top, left + underline, top + 1, color);
            }
            int top = this.getY() + (this.isSelected() ? 0 : 3);
            renderScrollingString(graphics, font, this.getMessage(), this.getX() + 1, top, this.getX() + this.getWidth() - 1, this.getY() + this.getHeight(), color);
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            this.defaultButtonNarrationText(output);
        }
    }
}
