package com.coolfreeze23.vbparity.frender.mixin.client;

import com.coolfreeze23.vbparity.frender.client.NativeSpriteMipmaps;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.texture.SpriteContents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * FIN-CLIENTUI-08 / FIN-RENDER-04: a sprite's mip levels are made by the current game's MipmapGenerator with the
 * sprite's own mipmap_strategy and alpha_cutoff_bias, and item sprites are point-sampled (NativeSpriteMipmaps).
 */
@Mixin(SpriteContents.class)
public abstract class SpriteContentsMipmapMixin {
    @WrapOperation(
        method = "increaseMipLevel",
        at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/texture/MipmapGenerator;generateMipLevels([Lcom/mojang/blaze3d/platform/NativeImage;I)[Lcom/mojang/blaze3d/platform/NativeImage;")
    )
    private NativeImage[] vbp$nativeMipmaps(NativeImage[] images, int mipLevel, Operation<NativeImage[]> original) {
        SpriteContents self = (SpriteContents) (Object) this;
        if (NativeSpriteMipmaps.handles(self, images)) {
            return NativeSpriteMipmaps.generate(self, images, mipLevel);
        }
        return original.call(images, mipLevel);
    }
}
