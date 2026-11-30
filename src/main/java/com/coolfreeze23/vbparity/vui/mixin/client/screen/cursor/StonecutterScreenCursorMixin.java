package com.coolfreeze23.vbparity.vui.mixin.client.screen.cursor;

import com.coolfreeze23.vbparity.vclient.NativeCursor;
import com.coolfreeze23.vbparity.vui.screen.NativeScreens;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.StonecutterScreen;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Native StonecutterScreen cursors: over the scroll bar (x+119, y+15, 12x54) a pointing hand when it can scroll,
 * up-down arrows while dragging, "not allowed" otherwise; over any recipe button (16x18) a pointing hand.
 */
@Mixin(StonecutterScreen.class)
public abstract class StonecutterScreenCursorMixin {
    @Shadow
    private boolean scrolling;

    @Shadow
    protected abstract boolean isScrollBarActive();

    @WrapOperation(method = "renderBg", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/gui/GuiGraphics;blitSprite(Lnet/minecraft/resources/ResourceLocation;IIII)V"))
    private void vbp$scrollerCursor(GuiGraphics graphics, ResourceLocation sprite, int x, int y, int w, int h, Operation<Void> original,
                                    @Local(argsOnly = true, ordinal = 0) int mouseX, @Local(argsOnly = true, ordinal = 1) int mouseY) {
        original.call(graphics, sprite, x, y, w, h);
        if (NativeScreens.on() && w == 12 && h == 15) {
            int top = ((AbstractContainerScreen<?>) (Object) this).getGuiTop() + 15;
            if (mouseX >= x && mouseY >= top && mouseX < x + 12 && mouseY < top + 54) {
                NativeCursor.request(this.isScrollBarActive() ? (this.scrolling ? NativeCursor.RESIZE_NS : NativeCursor.POINTING_HAND) : NativeCursor.NOT_ALLOWED);
            }
        }
    }

    @WrapOperation(method = "renderButtons", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/gui/GuiGraphics;blitSprite(Lnet/minecraft/resources/ResourceLocation;IIII)V"))
    private void vbp$recipeCursor(GuiGraphics graphics, ResourceLocation sprite, int x, int y, int w, int h, Operation<Void> original,
                                  @Local(argsOnly = true, ordinal = 0) int mouseX, @Local(argsOnly = true, ordinal = 1) int mouseY) {
        original.call(graphics, sprite, x, y, w, h);
        if (NativeScreens.on() && mouseX >= x && mouseY >= y && mouseX < x + 16 && mouseY < y + 18) {
            NativeCursor.request(NativeCursor.POINTING_HAND);
        }
    }
}
