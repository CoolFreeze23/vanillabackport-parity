package com.coolfreeze23.vbparity.vui.screen.book;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

/** Native 26.2 EditBox.setCentered(true) for a borderless box: the text is drawn (and clicked) centred in the box. */
public class CenteredEditBox extends EditBox {
    private final Font font;

    public CenteredEditBox(Font font, int x, int y, int width, int height, Component message) {
        super(font, x, y, width, height, message);
        this.font = font;
    }

    private int offset() {
        return Math.max(0, (this.width - this.font.width(this.getValue())) / 2);
    }

    @Override
    public void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        int offset = this.offset();
        graphics.pose().pushPose();
        graphics.pose().translate(offset, 0.0F, 0.0F);
        super.renderWidget(graphics, mouseX - offset, mouseY, partialTick);
        graphics.pose().popPose();
    }

    @Override
    public void onClick(double mouseX, double mouseY) {
        super.onClick(mouseX - this.offset(), mouseY);
    }
}
