package com.coolfreeze23.vbparity.rem.client;

import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.navigation.CommonInputs;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import org.jetbrains.annotations.Nullable;

/**
 * A dialog text body as native 26.2 builds it ({@code FocusableTextWidget.builder(text, font).maxWidth(width)
 * .alwaysShowBorder(false).backgroundFill(NEVER)}, centred, with a component click handler): a box exactly
 * {@code width} wide and {@code 9 * lines + 8} tall, the text wrapped at {@code width - 8} and centred with 4 px padding,
 * focusable (white outline while focused, no background), and a click (or Enter on the focused text) on a styled part
 * with a click event runs that event through the dialog.
 */
public class DialogTextWidget extends AbstractWidget {
    private static final int PADDING = 4;
    private static final int LINE_HEIGHT = 9;

    private final Font font;
    private final Consumer<Style> clickHandler;
    private final List<FormattedCharSequence> lines;

    public DialogTextWidget(Component message, Font font, int maxWidth, Consumer<Style> clickHandler) {
        super(0, 0, maxWidth, 0, message);
        this.font = font;
        this.clickHandler = clickHandler;
        this.lines = font.split(message, Math.max(0, maxWidth - PADDING * 2));
        this.setHeight(this.lines.size() * LINE_HEIGHT + PADDING * 2);
    }

    @Override
    protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        if (this.isFocused()) {
            graphics.renderOutline(this.getX(), this.getY(), this.getWidth(), this.getHeight(), -1);
        }
        int midX = this.getX() + this.getWidth() / 2;
        int y = this.getY() + PADDING;
        int color = 0xFFFFFF | (int) (this.alpha * 255.0F) << 24;
        for (FormattedCharSequence line : this.lines) {
            graphics.drawCenteredString(this.font, line, midX, y, color);
            y += LINE_HEIGHT;
        }
    }

    /** The style under a screen position, as native AbstractStringWidget finds it for clicks. */
    @Nullable
    private Style styleAt(double mouseX, double mouseY) {
        int index = (int) Math.floor((mouseY - this.getY() - PADDING) / LINE_HEIGHT);
        if (index < 0 || index >= this.lines.size()) {
            return null;
        }
        FormattedCharSequence line = this.lines.get(index);
        int lineX = this.getX() + this.getWidth() / 2 - this.font.width(line) / 2;
        int offset = (int) Math.floor(mouseX - lineX);
        return offset < 0 ? null : this.font.getSplitter().componentStyleAtWidth(line, offset);
    }

    @Override
    public void onClick(double mouseX, double mouseY) {
        Style style = styleAt(mouseX, mouseY);
        if (style != null && style.getClickEvent() != null) {
            this.clickHandler.accept(style);
        }
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (this.active && this.isFocused() && CommonInputs.selected(keyCode)) {
            Optional<Style> clickable = this.getMessage().visit((style, text) -> style.getClickEvent() != null ? Optional.of(style) : Optional.empty(), Style.EMPTY);
            if (clickable.isPresent()) {
                this.clickHandler.accept(clickable.get());
                return true;
            }
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void playDownSound(SoundManager soundManager) {
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        output.add(NarratedElementType.TITLE, this.getMessage());
    }
}
