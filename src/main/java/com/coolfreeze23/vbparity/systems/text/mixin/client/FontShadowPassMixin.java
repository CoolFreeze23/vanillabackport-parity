package com.coolfreeze23.vbparity.systems.text.mixin.client;

import com.coolfreeze23.vbparity.systems.text.NativeShadowRender;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.FormattedCharSequence;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * SYS-28. In the current game a style's shadow colour draws a shadow even when the text is drawn without one. For such
 * text, the characters with a shadow colour get their shadow in an extra pass before the text itself.
 */
@Mixin(Font.class)
public abstract class FontShadowPassMixin {
    @Shadow
    private float renderText(FormattedCharSequence text, float x, float y, int color, boolean dropShadow, Matrix4f matrix, MultiBufferSource buffer,
                             Font.DisplayMode displayMode, int backgroundColor, int packedLightCoords) {
        throw new AssertionError();
    }

    @Shadow
    private static int adjustColor(int color) {
        throw new AssertionError();
    }

    @Inject(method = "drawInternal(Lnet/minecraft/util/FormattedCharSequence;FFIZLorg/joml/Matrix4f;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/client/gui/Font$DisplayMode;II)I",
        at = @At("HEAD"))
    private void vbp$styledShadows(FormattedCharSequence text, float x, float y, int color, boolean dropShadow, Matrix4f matrix, MultiBufferSource buffer,
                                   Font.DisplayMode displayMode, int backgroundColor, int packedLightCoords, CallbackInfoReturnable<Integer> cir) {
        if (dropShadow || !NativeShadowRender.hasShadowColor(text)) {
            return;
        }
        NativeShadowRender.setExplicitOnly(true);
        try {
            this.renderText(text, x, y, adjustColor(color), true, new Matrix4f(matrix), buffer, displayMode, 0, packedLightCoords);
        } finally {
            NativeShadowRender.setExplicitOnly(false);
        }
    }
}
