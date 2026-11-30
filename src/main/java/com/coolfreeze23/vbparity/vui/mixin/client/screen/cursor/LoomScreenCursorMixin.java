package com.coolfreeze23.vbparity.vui.mixin.client.screen.cursor;

import com.coolfreeze23.vbparity.vclient.NativeCursor;
import com.coolfreeze23.vbparity.vui.screen.NativeScreens;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.LoomScreen;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Native LoomScreen cursors: over the scroll bar (x+119, y+13, 12x56) a pointing hand when it can scroll, up-down
 * arrows while dragging, "not allowed" otherwise; over a highlighted pattern button a pointing hand.
 */
@Mixin(LoomScreen.class)
public abstract class LoomScreenCursorMixin {
    @Shadow
    @Final
    private static ResourceLocation PATTERN_HIGHLIGHTED_SPRITE;
    @Shadow
    private boolean scrolling;
    @Shadow
    private boolean displayPatterns;

    @Shadow
    protected abstract int totalRowCount();

    @WrapOperation(method = "renderBg", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/gui/GuiGraphics;blitSprite(Lnet/minecraft/resources/ResourceLocation;IIII)V"))
    private void vbp$cursor(GuiGraphics graphics, ResourceLocation sprite, int x, int y, int w, int h, Operation<Void> original,
                            @Local(argsOnly = true, ordinal = 0) int mouseX, @Local(argsOnly = true, ordinal = 1) int mouseY) {
        original.call(graphics, sprite, x, y, w, h);
        if (!NativeScreens.on()) {
            return;
        }
        if (sprite.equals(PATTERN_HIGHLIGHTED_SPRITE)) {
            NativeCursor.request(NativeCursor.POINTING_HAND);
        } else if (w == 12 && h == 15 && sprite.getPath().startsWith("container/loom/scroller")) {
            int top = ((AbstractContainerScreen<?>) (Object) this).getGuiTop() + 13;
            if (mouseX >= x && mouseX < x + 12 && mouseY >= top && mouseY < top + 56) {
                boolean active = this.displayPatterns && this.totalRowCount() > 4;
                NativeCursor.request(active ? (this.scrolling ? NativeCursor.RESIZE_NS : NativeCursor.POINTING_HAND) : NativeCursor.NOT_ALLOWED);
            }
        }
    }
}
