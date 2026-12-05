package com.coolfreeze23.vbparity.rem.client;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractContainerWidget;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.layouts.Layout;
import net.minecraft.client.gui.layouts.LayoutElement;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

/**
 * Native 26.2 {@code ScrollableLayout} (reserve strategy BOTH) with its {@code AbstractScrollArea} container, for
 * 1.21.1, which has neither: the content is shown in a box at most {@code maxHeight} tall that scrolls 10 px per wheel
 * step, with the native scroll bar (6 px, 4 px from the content, the same width kept free on the left so the content
 * stays centred), dragging, and keyboard focus scrolling the focused widget into view.
 */
public class ScrollableBodyLayout implements Layout {
    private static final int SCROLLBAR_SPACING = 4;
    private static final int SCROLLBAR_WIDTH = 6;
    private static final int SCROLLBAR_MIN_HEIGHT = 32;
    private static final int SCROLL_RATE = 10;
    private static final ResourceLocation SCROLLER_SPRITE = ResourceLocation.withDefaultNamespace("widget/scroller");
    private static final ResourceLocation SCROLLER_BACKGROUND_SPRITE = ResourceLocation.withDefaultNamespace("widget/scroller_background");

    private final Layout content;
    private final Container container;
    private int maxHeight;

    public ScrollableBodyLayout(Minecraft minecraft, Layout content, int maxHeight) {
        this.content = content;
        this.maxHeight = maxHeight;
        this.container = new Container(minecraft, maxHeight);
    }

    public void setMaxHeight(int maxHeight) {
        this.maxHeight = maxHeight;
        this.container.setHeight(Math.min(this.content.getHeight(), maxHeight));
        this.container.refreshScrollAmount();
    }

    @Override
    public void arrangeElements() {
        this.content.arrangeElements();
        this.container.setWidth(this.content.getWidth() + 2 * scrollbarReserve());
        this.container.setHeight(Mth.clamp(this.container.getHeight(), 0, this.maxHeight));
        this.container.refreshChildren();
        this.container.refreshScrollAmount();
    }

    private static int scrollbarReserve() {
        return SCROLLBAR_SPACING + SCROLLBAR_WIDTH;
    }

    @Override
    public void visitChildren(Consumer<LayoutElement> visitor) {
        visitor.accept(this.container);
    }

    @Override
    public void setX(int x) {
        this.container.setX(x);
    }

    @Override
    public void setY(int y) {
        this.container.setY(y);
    }

    @Override
    public int getX() {
        return this.container.getX();
    }

    @Override
    public int getY() {
        return this.container.getY();
    }

    @Override
    public int getWidth() {
        return this.container.getWidth();
    }

    @Override
    public int getHeight() {
        return this.container.getHeight();
    }

    /** Native ScrollableLayout.Container over AbstractContainerWidget/AbstractScrollArea. */
    private final class Container extends AbstractContainerWidget {
        private final Minecraft minecraft;
        private final List<AbstractWidget> children = new ArrayList<>();
        private double scrollAmount;
        private boolean scrolling;

        Container(Minecraft minecraft, int height) {
            super(0, 0, 0, height, CommonComponents.EMPTY);
            this.minecraft = minecraft;
            refreshChildren();
        }

        void refreshChildren() {
            this.children.clear();
            ScrollableBodyLayout.this.content.visitWidgets(this.children::add);
        }

        private int contentHeight() {
            return ScrollableBodyLayout.this.content.getHeight();
        }

        // ---- AbstractScrollArea

        double scrollAmount() {
            return this.scrollAmount;
        }

        void setScrollAmount(double amount) {
            this.scrollAmount = Mth.clamp(amount, 0.0, (double) maxScrollAmount());
            ScrollableBodyLayout.this.content.setY(this.getY() - (int) this.scrollAmount);
        }

        void refreshScrollAmount() {
            setScrollAmount(this.scrollAmount);
        }

        int maxScrollAmount() {
            return Math.max(0, contentHeight() - this.height);
        }

        private boolean scrollable() {
            return maxScrollAmount() > 0;
        }

        private int scrollerHeight() {
            return Mth.clamp((int) ((float) (this.height * this.height) / contentHeight()), SCROLLBAR_MIN_HEIGHT, this.height - 8);
        }

        private int scrollBarX() {
            return this.getRight() - SCROLLBAR_WIDTH;
        }

        private int scrollBarY() {
            return maxScrollAmount() == 0 ? this.getY()
                : Math.max(this.getY(), (int) this.scrollAmount * (this.height - scrollerHeight()) / maxScrollAmount() + this.getY());
        }

        private boolean isOverScrollbar(double x, double y) {
            return x >= scrollBarX() && x <= scrollBarX() + SCROLLBAR_WIDTH && y >= this.getY() && y < this.getBottom();
        }

        @Override
        public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
            if (!this.visible) {
                return false;
            }
            setScrollAmount(this.scrollAmount - scrollY * SCROLL_RATE);
            return true;
        }

        @Override
        public boolean mouseClicked(double mouseX, double mouseY, int button) {
            this.scrolling = scrollable() && isValidClickButton(button) && isOverScrollbar(mouseX, mouseY);
            return super.mouseClicked(mouseX, mouseY, button) || this.scrolling;
        }

        @Override
        public boolean mouseReleased(double mouseX, double mouseY, int button) {
            if (isValidClickButton(button)) {
                this.scrolling = false;
            }
            return super.mouseReleased(mouseX, mouseY, button);
        }

        @Override
        public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
            if (this.scrolling) {
                if (mouseY < this.getY()) {
                    setScrollAmount(0.0);
                } else if (mouseY > this.getBottom()) {
                    setScrollAmount(maxScrollAmount());
                } else {
                    double max = Math.max(1, maxScrollAmount());
                    int barHeight = scrollerHeight();
                    double yDragScale = Math.max(1.0, max / (this.height - barHeight));
                    setScrollAmount(this.scrollAmount + dragY * yDragScale);
                }
            }
            return super.mouseDragged(mouseX, mouseY, button, dragX, dragY) || this.scrolling;
        }

        // ---- ScrollableLayout.Container

        @Override
        protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            graphics.enableScissor(this.getX(), this.getY(), this.getX() + this.width, this.getY() + this.height);
            for (AbstractWidget child : this.children) {
                child.render(graphics, mouseX, mouseY, partialTick);
            }
            graphics.disableScissor();
            if (scrollable()) {
                int x = scrollBarX();
                graphics.blitSprite(SCROLLER_BACKGROUND_SPRITE, x, this.getY(), SCROLLBAR_WIDTH, this.getHeight());
                graphics.blitSprite(SCROLLER_SPRITE, x, scrollBarY(), SCROLLBAR_WIDTH, scrollerHeight());
            }
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
        }

        @Override
        public void setFocused(@Nullable GuiEventListener focused) {
            super.setFocused(focused);
            if (focused != null && this.minecraft.getLastInputType().isKeyboard()) {
                ScreenRectangle area = this.getRectangle();
                ScreenRectangle focusedRect = focused.getRectangle();
                int topDelta = focusedRect.top() - area.top();
                int bottomDelta = focusedRect.bottom() - area.bottom();
                if (topDelta < 0) {
                    setScrollAmount(this.scrollAmount + topDelta - SCROLL_RATE);
                } else if (bottomDelta > 0) {
                    setScrollAmount(this.scrollAmount + bottomDelta + SCROLL_RATE);
                }
            }
        }

        @Override
        public void setX(int x) {
            super.setX(x);
            ScrollableBodyLayout.this.content.setX(x + scrollbarReserve());
        }

        @Override
        public void setY(int y) {
            super.setY(y);
            ScrollableBodyLayout.this.content.setY(y - (int) this.scrollAmount);
        }

        @Override
        public List<? extends GuiEventListener> children() {
            return this.children;
        }
    }
}
