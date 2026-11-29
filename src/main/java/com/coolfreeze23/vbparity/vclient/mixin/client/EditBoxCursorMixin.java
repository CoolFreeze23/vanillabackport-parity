package com.coolfreeze23.vbparity.vclient.mixin.client;

import com.coolfreeze23.vbparity.vclient.NativeCursor;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** CL-13: native EditBox cursor, I-beam over an editable box and "not allowed" over a read-only one. */
@Mixin(EditBox.class)
public abstract class EditBoxCursorMixin {
    @Shadow
    private boolean isEditable;

    @Inject(method = "renderWidget", at = @At("TAIL"))
    private void vbp$cursor(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        EditBox self = (EditBox) (Object) this;
        if (self.isVisible() && self.isHovered()) {
            NativeCursor.request(this.isEditable ? NativeCursor.IBEAM : NativeCursor.NOT_ALLOWED);
        }
    }
}
