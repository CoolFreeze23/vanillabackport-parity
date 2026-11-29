package com.coolfreeze23.vbparity.vclient.mixin.client;

import com.coolfreeze23.vbparity.vclient.NativeCursor;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.network.chat.Style;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** CL-13: the hand over clickable chat text and shift-click insertions (native GuiGraphicsExtractor / ChatComponent). */
@Mixin(ChatScreen.class)
public abstract class ChatScreenCursorMixin {
    @Shadow
    @Nullable
    protected abstract Style getComponentStyleAt(double mouseX, double mouseY);

    @Inject(method = "render", at = @At("TAIL"))
    private void vbp$cursor(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        Style style = this.getComponentStyleAt(mouseX, mouseY);
        if (style != null && (style.getClickEvent() != null || style.getInsertion() != null)) {
            NativeCursor.request(NativeCursor.POINTING_HAND);
        }
    }
}
