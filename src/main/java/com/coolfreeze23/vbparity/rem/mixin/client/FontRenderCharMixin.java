package com.coolfreeze23.vbparity.rem.mixin.client;

import com.coolfreeze23.vbparity.rem.client.ObjectTextFonts;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.font.glyphs.BakedGlyph;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * FIN-SERVER-14: native sprite glyphs ({@code PlainTextRenderable}) draw once even in bold text (bold only adds 1 to the
 * advance); 1.21.1's renderChar draws a bold glyph a second time 1 px to the right.
 */
@Mixin(Font.class)
public abstract class FontRenderCharMixin {
    @Inject(method = "renderChar", at = @At("HEAD"), cancellable = true)
    private void vbp$objectGlyphOnce(BakedGlyph glyph, boolean bold, boolean italic, float boldOffset, float x, float y, Matrix4f matrix,
                                     VertexConsumer buffer, float red, float green, float blue, float alpha, int packedLight, CallbackInfo ci) {
        if (bold && glyph instanceof ObjectTextFonts.ObjectGlyph) {
            glyph.render(italic, x, y, matrix, buffer, red, green, blue, alpha, packedLight);
            ci.cancel();
        }
    }
}
