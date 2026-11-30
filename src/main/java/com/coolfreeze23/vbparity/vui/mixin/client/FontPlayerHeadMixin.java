package com.coolfreeze23.vbparity.vui.mixin.client;

import com.coolfreeze23.vbparity.vui.head.client.PlayerHeadFonts;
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

/** Native FontManager: a player-sprite font description resolves to the player glyph provider (vbparity:player_head/...). */
@Mixin(Font.class)
public abstract class FontPlayerHeadMixin {
    @Shadow @Final private Function<ResourceLocation, FontSet> fonts;

    @Inject(method = "getFontSet", at = @At("HEAD"), cancellable = true)
    private void vbp$playerHead(ResourceLocation id, CallbackInfoReturnable<FontSet> cir) {
        if (PlayerHeadFonts.isHeadFont(id)) {
            cir.setReturnValue(PlayerHeadFonts.fontSet(id, this.fonts));
        }
    }
}
