package com.coolfreeze23.vbparity.systems.component.mixin.client;

import com.coolfreeze23.vbparity.systems.component.NativeComponents;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.TooltipRenderUtil;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Native {@code tooltip_style}: a styled stack's tooltip is drawn with the {@code tooltip/<style>_background} and
 * {@code tooltip/<style>_frame} GUI sprites (native layout: 3 px padding plus a 9 px sprite margin) instead of the
 * 1.21.1 gradient. The style of the stack being drawn is set by TooltipStackMixin.
 */
@Mixin(TooltipRenderUtil.class)
public abstract class TooltipStyleMixin {
    @Inject(method = "renderTooltipBackground(Lnet/minecraft/client/gui/GuiGraphics;IIIIIIIII)V", at = @At("HEAD"), cancellable = true)
    private static void vbp$styledTooltip(GuiGraphics graphics, int x, int y, int w, int h, int z, int bgTop, int bgBottom, int borderTop,
                                          int borderBottom, CallbackInfo ci) {
        ResourceLocation style = com.coolfreeze23.vbparity.systems.component.client.TooltipStyleState.style;
        if (style == null || !NativeComponents.on()) {
            return;
        }
        int x0 = x - 3 - 9;
        int y0 = y - 3 - 9;
        int pw = w + 3 + 3 + 18;
        int ph = h + 3 + 3 + 18;
        graphics.pose().pushPose();
        graphics.pose().translate(0.0F, 0.0F, (float) z);
        graphics.blitSprite(style.withPath(p -> "tooltip/" + p + "_background"), x0, y0, pw, ph);
        graphics.blitSprite(style.withPath(p -> "tooltip/" + p + "_frame"), x0, y0, pw, ph);
        graphics.pose().popPose();
        ci.cancel();
    }
}
