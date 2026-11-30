package com.coolfreeze23.vbparity.vui.mixin.client.screen.cursor;

import com.coolfreeze23.vbparity.vclient.NativeCursor;
import com.coolfreeze23.vbparity.vui.screen.NativeScreens;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.EnchantmentScreen;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** Native EnchantmentScreen cursor: a pointing hand over an enchantment the player can pick (its highlighted slot). */
@Mixin(EnchantmentScreen.class)
public abstract class EnchantmentScreenCursorMixin {
    @Shadow
    @Final
    private static ResourceLocation ENCHANTMENT_SLOT_HIGHLIGHTED_SPRITE;

    @WrapOperation(method = "renderBg", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/gui/GuiGraphics;blitSprite(Lnet/minecraft/resources/ResourceLocation;IIII)V"))
    private void vbp$cursor(GuiGraphics graphics, ResourceLocation sprite, int x, int y, int w, int h, Operation<Void> original) {
        original.call(graphics, sprite, x, y, w, h);
        if (NativeScreens.on() && sprite.equals(ENCHANTMENT_SLOT_HIGHLIGHTED_SPRITE)) {
            NativeCursor.request(NativeCursor.POINTING_HAND);
        }
    }
}
