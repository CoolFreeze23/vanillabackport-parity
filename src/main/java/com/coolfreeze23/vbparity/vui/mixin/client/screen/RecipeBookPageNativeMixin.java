package com.coolfreeze23.vbparity.vui.mixin.client.screen;

import com.coolfreeze23.vbparity.vui.screen.NativeScreens;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.StateSwitchingButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.recipebook.RecipeBookPage;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Native RecipeBookPage: "Next Page" / "Previous Page" tooltips on the arrows, page counter drawn with a shadow. */
@Mixin(RecipeBookPage.class)
public abstract class RecipeBookPageNativeMixin {
    @Shadow private StateSwitchingButton forwardButton;
    @Shadow private StateSwitchingButton backButton;

    @Inject(method = "init", at = @At("TAIL"))
    private void vbp$pageTooltips(CallbackInfo ci) {
        if (NativeScreens.on()) {
            this.forwardButton.setTooltip(Tooltip.create(Component.translatable("gui.recipebook.next_page")));
            this.backButton.setTooltip(Tooltip.create(Component.translatable("gui.recipebook.previous_page")));
        }
    }

    @WrapOperation(method = "render", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/gui/GuiGraphics;drawString(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;IIIZ)I"))
    private int vbp$counterShadow(GuiGraphics graphics, Font font, Component text, int x, int y, int color, boolean shadow, Operation<Integer> original) {
        return original.call(graphics, font, text, x, y, color, shadow || NativeScreens.on());
    }
}
