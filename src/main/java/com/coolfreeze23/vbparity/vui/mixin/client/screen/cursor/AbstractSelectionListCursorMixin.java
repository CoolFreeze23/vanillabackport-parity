package com.coolfreeze23.vbparity.vui.mixin.client.screen.cursor;

import com.coolfreeze23.vbparity.vclient.NativeCursor;
import com.coolfreeze23.vbparity.vui.screen.NativeScreens;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSelectionList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Native AbstractScrollArea.extractScrollbar for lists (world list, server list, options, key binds, statistics...):
 * over the scroll bar a pointing hand, up-down arrows while dragging it.
 */
@Mixin(AbstractSelectionList.class)
public abstract class AbstractSelectionListCursorMixin {
    @Shadow
    private boolean scrolling;

    @Shadow
    protected abstract boolean scrollbarVisible();

    @Shadow
    protected abstract int getScrollbarPosition();

    @Inject(method = "renderWidget", at = @At("TAIL"))
    private void vbp$scrollbarCursor(GuiGraphics graphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        if (!NativeScreens.on() || !this.scrollbarVisible()) {
            return;
        }
        AbstractSelectionList<?> self = (AbstractSelectionList<?>) (Object) this;
        int x = this.getScrollbarPosition();
        if (mouseX >= x && mouseX < x + 6 && mouseY >= self.getY() && mouseY < self.getBottom()) {
            NativeCursor.request(this.scrolling ? NativeCursor.RESIZE_NS : NativeCursor.POINTING_HAND);
        }
    }
}
