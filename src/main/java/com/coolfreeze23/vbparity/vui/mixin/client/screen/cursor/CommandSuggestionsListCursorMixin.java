package com.coolfreeze23.vbparity.vui.mixin.client.screen.cursor;

import com.coolfreeze23.vbparity.vclient.NativeCursor;
import com.coolfreeze23.vbparity.vui.screen.NativeScreens;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.Rect2i;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Native CommandSuggestions.SuggestionsList: a pointing hand over the suggestion list. */
@Mixin(targets = "net.minecraft.client.gui.components.CommandSuggestions$SuggestionsList")
public abstract class CommandSuggestionsListCursorMixin {
    @Shadow
    @Final
    private Rect2i rect;

    @Inject(method = "render", at = @At("TAIL"))
    private void vbp$cursor(GuiGraphics graphics, int mouseX, int mouseY, CallbackInfo ci) {
        if (NativeScreens.on() && this.rect.contains(mouseX, mouseY)) {
            NativeCursor.request(NativeCursor.POINTING_HAND);
        }
    }
}
