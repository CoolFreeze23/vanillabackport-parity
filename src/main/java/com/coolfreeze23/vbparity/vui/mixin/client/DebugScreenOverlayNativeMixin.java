package com.coolfreeze23.vbparity.vui.mixin.client;

import com.coolfreeze23.vbparity.vui.debug.DebugEntryList;
import com.coolfreeze23.vbparity.vui.debug.NativeDebugOverlay;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.DebugScreenOverlay;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Native configurable debug screen: the overlay draws the enabled entries (entries set to "Always" show with F3
 * closed), and the charts need the overlay itself to be open, like native showFpsCharts / showNetworkCharts.
 */
@Mixin(DebugScreenOverlay.class)
public abstract class DebugScreenOverlayNativeMixin {
    @Shadow @Final private Minecraft minecraft;
    @Shadow private boolean renderDebug;
    @Shadow private boolean renderProfilerChart;
    @Shadow private boolean renderFpsCharts;
    @Shadow private boolean renderNetworkCharts;

    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void vbp$nativeRender(GuiGraphics graphics, CallbackInfo ci) {
        if (DebugEntryList.on()) {
            // Native draws the overlay after the screen (on top of it); with a screen open it is drawn from the
            // screen's post-render event instead (DebugOverlayOnScreens).
            if (this.minecraft.screen == null || NativeDebugOverlay.drawingOverScreen) {
                NativeDebugOverlay.render((DebugScreenOverlay) (Object) this, graphics);
            }
            ci.cancel();
        }
    }

    @Inject(method = "showDebugScreen", at = @At("HEAD"), cancellable = true)
    private void vbp$showDebugScreen(CallbackInfoReturnable<Boolean> cir) {
        if (DebugEntryList.on()) {
            boolean anyEnabled = this.renderDebug || !DebugEntryList.get().getCurrentlyEnabled().isEmpty();
            cir.setReturnValue(anyEnabled && (!this.minecraft.options.hideGui || this.minecraft.screen != null));
        }
    }

    @Inject(method = "showProfilerChart", at = @At("HEAD"), cancellable = true)
    private void vbp$profilerChart(CallbackInfoReturnable<Boolean> cir) {
        if (DebugEntryList.on()) {
            cir.setReturnValue(this.renderDebug && this.renderProfilerChart);
        }
    }

    @Inject(method = "showFpsCharts", at = @At("HEAD"), cancellable = true)
    private void vbp$fpsCharts(CallbackInfoReturnable<Boolean> cir) {
        if (DebugEntryList.on()) {
            cir.setReturnValue(this.renderDebug && this.renderFpsCharts);
        }
    }

    @Inject(method = "showNetworkCharts", at = @At("HEAD"), cancellable = true)
    private void vbp$networkCharts(CallbackInfoReturnable<Boolean> cir) {
        if (DebugEntryList.on()) {
            cir.setReturnValue(this.renderDebug && this.renderNetworkCharts);
        }
    }
}
