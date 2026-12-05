package com.coolfreeze23.vbparity.fui.mixin.client;

import com.coolfreeze23.vbparity.fui.FuiSwitches;
import com.coolfreeze23.vbparity.fui.client.StretchInner;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.metadata.gui.GuiSpriteScaling;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/**
 * FIN-CLIENTUI-09: native GuiGraphicsExtractor.blitNineSliceInnerSegment: with {@code stretch_inner} the edge and centre
 * parts of a nine-slice sprite are one stretched quad of their texture region instead of tiles.
 */
@Mixin(GuiGraphics.class)
public abstract class GuiGraphicsStretchInnerMixin {
    @Shadow
    abstract void innerBlit(ResourceLocation atlasLocation, int x1, int x2, int y1, int y2, int blitOffset, float minU, float maxU,
                            float minV, float maxV);

    @WrapOperation(method = "blitNineSlicedSprite",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;blitTiledSprite(Lnet/minecraft/client/renderer/texture/TextureAtlasSprite;IIIIIIIIIII)V"))
    private void vbp$stretchInner(GuiGraphics self, TextureAtlasSprite sprite, int x, int y, int blitOffset, int width, int height,
                                  int textureX, int textureY, int textureWidth, int textureHeight, int spriteWidth, int spriteHeight,
                                  Operation<Void> original, @Local(argsOnly = true) GuiSpriteScaling.NineSlice nineSlice) {
        if (!FuiSwitches.screens() || !((StretchInner) (Object) nineSlice).vbp$stretchInner()) {
            original.call(self, sprite, x, y, blitOffset, width, height, textureX, textureY, textureWidth, textureHeight, spriteWidth, spriteHeight);
            return;
        }
        if (width > 0 && height > 0) {
            this.innerBlit(sprite.atlasLocation(), x, x + width, y, y + height, blitOffset,
                sprite.getU((float) textureX / spriteWidth), sprite.getU((float) (textureX + textureWidth) / spriteWidth),
                sprite.getV((float) textureY / spriteHeight), sprite.getV((float) (textureY + textureHeight) / spriteHeight));
        }
    }
}
