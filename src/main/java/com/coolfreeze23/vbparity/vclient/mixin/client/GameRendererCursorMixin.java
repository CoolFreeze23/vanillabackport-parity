package com.coolfreeze23.vbparity.vclient.mixin.client;

import com.coolfreeze23.vbparity.vclient.NativeCursor;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** CL-13: one cursor shape per frame, applied after the screen is drawn (native Gui: graphics.applyCursor). */
@Mixin(GameRenderer.class)
public abstract class GameRendererCursorMixin {
    @Inject(method = "render", at = @At("HEAD"))
    private void vbp$cursorFrameStart(DeltaTracker deltaTracker, boolean renderLevel, CallbackInfo ci) {
        NativeCursor.beginFrame();
    }

    @Inject(method = "render", at = @At("TAIL"))
    private void vbp$cursorFrameEnd(DeltaTracker deltaTracker, boolean renderLevel, CallbackInfo ci) {
        NativeCursor.endFrame();
    }
}
