package com.coolfreeze23.vbparity.vui.mixin.client.screen.cursor;

import com.coolfreeze23.vbparity.vclient.NativeCursor;
import com.coolfreeze23.vbparity.vui.screen.NativeScreens;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.MerchantScreen;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Native MerchantScreen cursor: over the active trade-list scroller (6x27) a pointing hand, up-down arrows while dragging. */
@Mixin(MerchantScreen.class)
public abstract class MerchantScreenCursorMixin {
    @Shadow
    @Final
    private static ResourceLocation SCROLLER_SPRITE;
    @Shadow
    private boolean isDragging;

    @Unique
    private int vbp$mouseX;
    @Unique
    private int vbp$mouseY;

    @Inject(method = "render", at = @At("HEAD"))
    private void vbp$mouse(GuiGraphics graphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        this.vbp$mouseX = mouseX;
        this.vbp$mouseY = mouseY;
    }

    @WrapOperation(method = "renderScroller", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/gui/GuiGraphics;blitSprite(Lnet/minecraft/resources/ResourceLocation;IIIII)V"))
    private void vbp$cursor(GuiGraphics graphics, ResourceLocation sprite, int x, int y, int blitOffset, int w, int h, Operation<Void> original) {
        original.call(graphics, sprite, x, y, blitOffset, w, h);
        if (NativeScreens.on() && sprite.equals(SCROLLER_SPRITE)
            && this.vbp$mouseX >= x && this.vbp$mouseX < x + 6 && this.vbp$mouseY >= y && this.vbp$mouseY <= y + 27) {
            NativeCursor.request(this.isDragging ? NativeCursor.RESIZE_NS : NativeCursor.POINTING_HAND);
        }
    }
}
