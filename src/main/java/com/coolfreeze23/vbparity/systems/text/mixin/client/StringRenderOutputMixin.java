package com.coolfreeze23.vbparity.systems.text.mixin.client;

import com.coolfreeze23.vbparity.systems.text.NativeShadow;
import com.coolfreeze23.vbparity.systems.text.NativeShadowRender;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.font.FontSet;
import net.minecraft.client.gui.font.glyphs.BakedGlyph;
import net.minecraft.client.gui.font.glyphs.EmptyGlyph;
import com.mojang.blaze3d.font.GlyphInfo;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.network.chat.Style;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * SYS-28. Native {@code Font.PreparedTextBuilder.getShadowColor}: a character whose style has a shadow colour draws its
 * shadow in that colour (alpha multiplied by the text's alpha when the text is not opaque), instead of the text colour
 * at a quarter brightness. In the extra shadow pass for text drawn without a shadow, characters without a shadow colour
 * only advance.
 */
@Mixin(targets = "net.minecraft.client.gui.Font$StringRenderOutput")
public abstract class StringRenderOutputMixin {
    @Shadow
    @Final
    private boolean dropShadow;
    @Shadow
    @Final
    private float a;
    @Shadow
    @Final
    private Matrix4f pose;
    @Shadow
    @Final
    private Font.DisplayMode mode;
    @Shadow
    @Final
    private int packedLightCoords;
    @Shadow
    @Final
    MultiBufferSource bufferSource;
    @Shadow
    float x;
    @Shadow
    float y;
    @Shadow
    @Final
    Font this$0;

    @Shadow
    private void addEffect(BakedGlyph.Effect effect) {
        throw new AssertionError();
    }

    @Inject(method = "accept", at = @At("HEAD"), cancellable = true)
    private void vbp$nativeShadowColor(int position, Style style, int codePoint, CallbackInfoReturnable<Boolean> cir) {
        if (!this.dropShadow) {
            return;
        }
        Integer shadow = NativeShadow.get(style);
        boolean explicitOnly = NativeShadowRender.explicitOnly();
        if (shadow == null && !explicitOnly) {
            return;
        }
        FontAccessor font = (FontAccessor) this.this$0;
        FontSet fontSet = font.vbp$getFontSet(style.getFont());
        GlyphInfo info = fontSet.getGlyphInfo(codePoint, font.vbp$filterFishyGlyphs());
        boolean bold = style.isBold();
        float advance = info.getAdvance(bold);
        if (shadow == null) {
            this.x += advance;
            cir.setReturnValue(true);
            return;
        }
        BakedGlyph glyph = style.isObfuscated() && codePoint != 32 ? fontSet.getRandomGlyph(info) : fontSet.getGlyph(codePoint);
        float red = (shadow >> 16 & 0xFF) / 255.0F;
        float green = (shadow >> 8 & 0xFF) / 255.0F;
        float blue = (shadow & 0xFF) / 255.0F;
        float shadowAlpha = (shadow >>> 24) / 255.0F;
        float alpha = this.a != 1.0F ? Math.round(this.a * shadowAlpha * 255.0F) / 255.0F : shadowAlpha;
        if (!(glyph instanceof EmptyGlyph)) {
            float boldOffset = bold ? info.getBoldOffset() : 0.0F;
            float offset = info.getShadowOffset();
            VertexConsumer buffer = this.bufferSource.getBuffer(glyph.renderType(this.mode));
            font.vbp$renderChar(glyph, bold, style.isItalic(), boldOffset, this.x + offset, this.y + offset, this.pose, buffer, red, green, blue, alpha,
                this.packedLightCoords);
        }
        if (style.isStrikethrough()) {
            this.addEffect(new BakedGlyph.Effect(this.x, this.y + 1.0F + 4.5F, this.x + 1.0F + advance, this.y + 1.0F + 4.5F - 1.0F, 0.01F,
                red, green, blue, alpha));
        }
        if (style.isUnderlined()) {
            this.addEffect(new BakedGlyph.Effect(this.x, this.y + 1.0F + 9.0F, this.x + 1.0F + advance, this.y + 1.0F + 9.0F - 1.0F, 0.01F,
                red, green, blue, alpha));
        }
        this.x += advance;
        cir.setReturnValue(true);
    }
}
