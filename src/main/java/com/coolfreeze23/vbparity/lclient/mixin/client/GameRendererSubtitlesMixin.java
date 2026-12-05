package com.coolfreeze23.vbparity.lclient.mixin.client;

import com.coolfreeze23.vbparity.lclient.sound.NativeSubtitles;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.toasts.ToastComponent;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Native Gui.extractRenderState: deferred subtitles after the screen and the toasts (see NativeSubtitles). */
@Mixin(GameRenderer.class)
public abstract class GameRendererSubtitlesMixin {
    @WrapOperation(method = "render(Lnet/minecraft/client/DeltaTracker;Z)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/toasts/ToastComponent;render(Lnet/minecraft/client/gui/GuiGraphics;)V"))
    private void vbp$deferredSubtitles(ToastComponent toasts, GuiGraphics graphics, Operation<Void> original) {
        original.call(toasts, graphics);
        NativeSubtitles.renderDeferred(graphics);
    }
}
