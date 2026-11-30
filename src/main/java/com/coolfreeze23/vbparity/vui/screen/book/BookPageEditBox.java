package com.coolfreeze23.vbparity.vui.screen.book;

import com.coolfreeze23.vbparity.vclient.NativeCursor;
import com.coolfreeze23.vbparity.vui.screen.LineLimited;
import net.minecraft.Util;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.MultiLineEditBox;
import net.minecraft.client.gui.components.MultilineTextField;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.CommonComponents;

/**
 * Native 26.2 MultiLineEditBox as the book editor builds it (no background, no decorations, black text without
 * shadow, black cursor; MultiLineEditBox.extractContents), on the 1.21.1 MultiLineEditBox and MultilineTextField.
 */
public class BookPageEditBox extends MultiLineEditBox {
    private static final int TEXT_COLOR = -16777216;
    private static final int CURSOR_COLOR = -16777216;
    private final Font font;
    private long focusedTime = Util.getMillis();

    public BookPageEditBox(Font font, int x, int y, int width, int height) {
        super(font, x, y, width, height, CommonComponents.EMPTY, CommonComponents.EMPTY);
        this.font = font;
    }

    public void setLineLimit(int lineLimit) {
        ((LineLimited) this.textField).vbp$setLineLimit(lineLimit);
    }

    @Override
    public void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        if (this.visible) {
            graphics.enableScissor(this.getX() + 1, this.getY() + 1, this.getX() + this.width - 1, this.getY() + this.height - 1);
            graphics.pose().pushPose();
            graphics.pose().translate(0.0, -this.scrollAmount(), 0.0);
            this.renderContents(graphics, mouseX, mouseY, partialTick);
            graphics.pose().popPose();
            graphics.disableScissor();
        }
    }

    @Override
    protected void renderContents(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        MultilineTextField field = this.textField;
        String value = field.value();
        int cursor = field.cursor();
        boolean showCursor = this.isFocused() && (Util.getMillis() - this.focusedTime) / 300L % 2L == 0L;
        boolean insertCursor = cursor < value.length();
        int cursorX = 0;
        int cursorY = 0;
        int drawTop = this.getY() + this.innerPadding();
        int innerLeft = this.getX() + this.innerPadding();
        boolean hasDrawnCursor = false;
        for (MultilineTextField.StringView line : field.iterateLines()) {
            boolean visible = this.withinContentAreaTopBottom(drawTop, drawTop + 9);
            if (!hasDrawnCursor && showCursor && insertCursor && cursor >= line.beginIndex() && cursor <= line.endIndex()) {
                if (visible) {
                    String before = value.substring(line.beginIndex(), cursor);
                    int beforeRight = innerLeft + this.font.width(before);
                    String after = value.substring(cursor, line.endIndex());
                    graphics.drawString(this.font, before, innerLeft, drawTop, TEXT_COLOR, false);
                    graphics.drawString(this.font, after, beforeRight, drawTop, TEXT_COLOR, false);
                    // Native TextCursorUtils.extractInsertCursor.
                    graphics.fill(beforeRight, drawTop - 1, beforeRight + 1, drawTop + 9 + 1, CURSOR_COLOR);
                    hasDrawnCursor = true;
                }
            } else if (visible) {
                String text = value.substring(line.beginIndex(), line.endIndex());
                graphics.drawString(this.font, text, innerLeft, drawTop, TEXT_COLOR, false);
                if (showCursor && !insertCursor) {
                    cursorX = innerLeft + this.font.width(text);
                    cursorY = drawTop;
                }
            }
            drawTop += 9;
        }
        if (showCursor && !insertCursor && this.withinContentAreaTopBottom(cursorY, cursorY + 9)) {
            graphics.drawString(this.font, "_", cursorX, cursorY, CURSOR_COLOR, false);
        }
        if (field.hasSelection()) {
            MultilineTextField.StringView selection = field.getSelected();
            int drawX = this.getX() + this.innerPadding();
            drawTop = this.getY() + this.innerPadding();
            for (MultilineTextField.StringView line : field.iterateLines()) {
                if (selection.beginIndex() > line.endIndex()) {
                    drawTop += 9;
                } else {
                    if (line.beginIndex() > selection.endIndex()) {
                        break;
                    }
                    if (this.withinContentAreaTopBottom(drawTop, drawTop + 9)) {
                        int begin = this.font.width(value.substring(line.beginIndex(), Math.max(selection.beginIndex(), line.beginIndex())));
                        int end = selection.endIndex() > line.endIndex()
                            ? this.width - this.innerPadding()
                            : this.font.width(value.substring(line.beginIndex(), selection.endIndex()));
                        graphics.fill(RenderType.guiTextHighlight(), drawX + begin, drawTop, drawX + end, drawTop + 9, -16776961);
                    }
                    drawTop += 9;
                }
            }
        }
        if (this.isHovered()) {
            NativeCursor.request(NativeCursor.IBEAM);
        }
    }

    @Override
    protected void renderDecorations(GuiGraphics graphics) {
    }

    @Override
    public void setFocused(boolean focused) {
        super.setFocused(focused);
        if (focused) {
            this.focusedTime = Util.getMillis();
        }
    }
}
