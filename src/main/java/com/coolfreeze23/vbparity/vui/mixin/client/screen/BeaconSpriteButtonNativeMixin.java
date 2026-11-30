package com.coolfreeze23.vbparity.vui.mixin.client.screen;

import com.coolfreeze23.vbparity.vui.screen.NativeScreens;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Native BeaconSpriteScreenButton: the Done / Cancel icon buttons show their label as a tooltip. */
@Mixin(targets = "net.minecraft.client.gui.screens.inventory.BeaconScreen$BeaconSpriteScreenButton")
public abstract class BeaconSpriteButtonNativeMixin {
    @Inject(method = "<init>", at = @At("TAIL"))
    private void vbp$tooltip(int x, int y, ResourceLocation sprite, Component message, CallbackInfo ci) {
        if (NativeScreens.on()) {
            ((AbstractWidget) (Object) this).setTooltip(Tooltip.create(message));
        }
    }
}
