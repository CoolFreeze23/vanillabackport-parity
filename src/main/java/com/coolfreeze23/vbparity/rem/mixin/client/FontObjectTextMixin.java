package com.coolfreeze23.vbparity.rem.mixin.client;

import com.coolfreeze23.vbparity.rem.client.ObjectTextFonts;
import java.util.function.Function;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.font.FontSet;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** FIN-SERVER-14: an object font id resolves to the object's glyph source (native FontManager: AtlasSprite / PlayerSprite). */
@Mixin(Font.class)
public abstract class FontObjectTextMixin {
    @Shadow @Final private Function<ResourceLocation, FontSet> fonts;

    @Inject(method = "getFontSet", at = @At("HEAD"), cancellable = true)
    private void vbp$objectFont(ResourceLocation id, CallbackInfoReturnable<FontSet> cir) {
        if (ObjectTextFonts.isObjectFont(id)) {
            cir.setReturnValue(ObjectTextFonts.fontSet(id, this.fonts));
        }
    }
}
