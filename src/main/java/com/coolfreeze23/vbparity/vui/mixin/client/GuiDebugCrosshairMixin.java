package com.coolfreeze23.vbparity.vui.mixin.client;

import com.coolfreeze23.vbparity.vui.debug.DebugEntryList;
import com.coolfreeze23.vbparity.vui.debug.NativeDebugEntries;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.components.DebugScreenOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Native Hud.extractCrosshair: the 3D crosshair is the "3d_crosshair" debug entry (in the overlay by default). */
@Mixin(Gui.class)
public abstract class GuiDebugCrosshairMixin {
    @WrapOperation(method = "renderCrosshair", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/gui/components/DebugScreenOverlay;showDebugScreen()Z"))
    private boolean vbp$crosshairEntry(DebugScreenOverlay overlay, Operation<Boolean> original) {
        if (DebugEntryList.on()) {
            return DebugEntryList.get().isCurrentlyEnabled(NativeDebugEntries.THREE_DIMENSIONAL_CROSSHAIR);
        }
        return original.call(overlay);
    }
}
