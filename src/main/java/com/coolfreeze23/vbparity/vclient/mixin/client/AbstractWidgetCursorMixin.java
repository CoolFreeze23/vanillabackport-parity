package com.coolfreeze23.vbparity.vclient.mixin.client;

import com.coolfreeze23.vbparity.vclient.NativeCursor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.MultiLineEditBox;
import net.minecraft.client.gui.components.StateSwitchingButton;
import net.minecraft.client.gui.screens.recipebook.RecipeBookTabButton;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * CL-13: native {@code AbstractWidget.handleCursor} for buttons (hand, or "not allowed" when inactive), sliders (hand,
 * east-west resize while dragged) and multi-line text boxes (I-beam). Single-line edit boxes are in EditBoxCursorMixin.
 * The 1.21.1 StateSwitchingButton (recipe-book tabs and filter) is a native ImageButton, so an AbstractButton; a
 * selected recipe-book tab keeps the arrow (native RecipeBookTabButton.handleCursor).
 */
@Mixin(AbstractWidget.class)
public abstract class AbstractWidgetCursorMixin {
    @Inject(method = "render", at = @At("TAIL"))
    private void vbp$cursor(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        AbstractWidget self = (AbstractWidget) (Object) this;
        if (!self.visible || !self.isHovered()) {
            return;
        }
        if (self instanceof AbstractSliderButton) {
            boolean dragging = Minecraft.getInstance().mouseHandler.isLeftPressed();
            NativeCursor.request(self.isActive() ? (dragging ? NativeCursor.RESIZE_EW : NativeCursor.POINTING_HAND) : NativeCursor.NOT_ALLOWED);
        } else if (self instanceof AbstractButton) {
            NativeCursor.request(self.isActive() ? NativeCursor.POINTING_HAND : NativeCursor.NOT_ALLOWED);
        } else if (self instanceof StateSwitchingButton button) {
            if (!(button instanceof RecipeBookTabButton) || !button.isStateTriggered()) {
                NativeCursor.request(self.isActive() ? NativeCursor.POINTING_HAND : NativeCursor.NOT_ALLOWED);
            }
        } else if (self instanceof MultiLineEditBox) {
            NativeCursor.request(NativeCursor.IBEAM);
        }
    }
}
