package com.coolfreeze23.vbparity.lclient.mixin.client;

import com.coolfreeze23.vbparity.vclient.NativeCursor;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractScrollWidget;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Native AbstractScrollArea.extractScrollbar for text areas (multi-line edit boxes, scrolling text, the telemetry event
 * list): over the 8 px scroll bar right of the widget a pointing hand, up-down arrows while dragging it (switch
 * native_cursor_shapes, checked inside NativeCursor).
 */
@Mixin(AbstractScrollWidget.class)
public abstract class AbstractScrollWidgetCursorMixin extends AbstractWidget {
    @Shadow
    private boolean scrolling;

    protected AbstractScrollWidgetCursorMixin(int x, int y, int width, int height, Component message) {
        super(x, y, width, height, message);
    }

    @Shadow
    protected abstract boolean scrollbarVisible();

    @Inject(method = "renderWidget", at = @At("TAIL"))
    private void vbp$scrollbarCursor(GuiGraphics graphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        if (!this.visible || !this.scrollbarVisible()) {
            return;
        }
        int x = this.getX() + this.width;
        if (mouseX >= x && mouseX <= x + 8 && mouseY >= this.getY() && mouseY < this.getY() + this.height) {
            NativeCursor.request(this.scrolling ? NativeCursor.RESIZE_NS : NativeCursor.POINTING_HAND);
        }
    }
}
