package com.coolfreeze23.vbparity.lclient.mixin.client;

import com.coolfreeze23.vbparity.vclient.NativeCursor;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.BookViewScreen;
import net.minecraft.network.chat.Style;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Native GuiGraphicsExtractor.extractDeferredElements for book pages: a pointing hand over text with a click event
 * (page links, commands, URLs) (switch native_cursor_shapes, checked inside NativeCursor).
 */
@Mixin(BookViewScreen.class)
public abstract class BookViewScreenCursorMixin {
    @Inject(method = "render", at = @At("TAIL"))
    private void vbp$linkCursor(GuiGraphics graphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        Style style = ((BookViewScreen) (Object) this).getClickedComponentStyleAt(mouseX, mouseY);
        if (style != null && style.getClickEvent() != null) {
            NativeCursor.request(NativeCursor.POINTING_HAND);
        }
    }
}
