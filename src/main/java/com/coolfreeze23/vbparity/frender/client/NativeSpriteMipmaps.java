package com.coolfreeze23.vbparity.frender.client;

import com.coolfreeze23.vbparity.frender.FRender;
import com.coolfreeze23.vbparity.frender.texture.NativeMipmaps;
import com.coolfreeze23.vbparity.frender.texture.TextureMipmapSection;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.neoforged.neoforge.client.ClientHooks;

/**
 * Applies NativeMipmaps to a sprite's NativeImage levels (FIN-CLIENTUI-08 strategies, FIN-RENDER-04 item sprites).
 * 1.21.1's NativeImage packs pixels as ABGR; the port works on ARGB.
 */
public final class NativeSpriteMipmaps {
    private NativeSpriteMipmaps() {
    }

    /** Whether this sprite's levels are made here instead of by 1.21.1's MipmapGenerator. */
    public static boolean handles(SpriteContents contents, NativeImage[] current) {
        if (current.length == 0 || current[0].format() != NativeImage.Format.RGBA) {
            return false;
        }
        return FRender.mipmaps() || FRender.atlasMipmaps() && isItemSprite(contents.name());
    }

    private static boolean isItemSprite(ResourceLocation name) {
        return name.getPath().startsWith("item/");
    }

    public static NativeImage[] generate(SpriteContents contents, NativeImage[] current, int mipLevel) {
        NativeMipmaps.Image[] levels = new NativeMipmaps.Image[current.length];
        for (int i = 0; i < current.length; i++) {
            levels[i] = read(current[i]);
        }
        int maxComputedLevel = ClientHooks.getMaxMipmapLevel(current[0].getWidth(), current[0].getHeight());
        NativeMipmaps.Image[] result;
        if (FRender.atlasMipmaps() && isItemSprite(contents.name())) {
            result = NativeMipmaps.pointSampled(levels, mipLevel, maxComputedLevel);
        } else {
            TextureMipmapSection section = contents.metadata().getSection(TextureMipmapSection.SERIALIZER).orElse(TextureMipmapSection.DEFAULT);
            boolean transparent = NativeMipmaps.hasTransparent(levels[0]);
            result = NativeMipmaps.generate(contents.name().getPath(), levels, mipLevel, section.strategy(), section.alphaCutoffBias(), transparent,
                maxComputedLevel);
        }
        if (result == levels) {
            for (int i = 0; i < current.length; i++) {
                write(levels[i], current[i]);
            }
            return current;
        }
        NativeImage[] out = new NativeImage[result.length];
        for (int i = 0; i < result.length; i++) {
            if (i < current.length) {
                write(result[i], current[i]);
                out[i] = current[i];
            } else {
                NativeImage image = new NativeImage(result[i].width, result[i].height, false);
                write(result[i], image);
                out[i] = image;
            }
        }
        return out;
    }

    private static NativeMipmaps.Image read(NativeImage image) {
        NativeMipmaps.Image out = new NativeMipmaps.Image(image.getWidth(), image.getHeight());
        for (int y = 0; y < out.height; y++) {
            for (int x = 0; x < out.width; x++) {
                out.set(x, y, swapRedBlue(image.getPixelRGBA(x, y)));
            }
        }
        return out;
    }

    private static void write(NativeMipmaps.Image from, NativeImage to) {
        for (int y = 0; y < from.height; y++) {
            for (int x = 0; x < from.width; x++) {
                to.setPixelRGBA(x, y, swapRedBlue(from.get(x, y)));
            }
        }
    }

    /** ABGR to ARGB and back. */
    private static int swapRedBlue(int color) {
        return color & 0xFF00FF00 | (color & 0xFF) << 16 | color >> 16 & 0xFF;
    }

    /**
     * FIN-RENDER-04: the mip level an atlas is stitched with. The current game mipmaps only the block atlas; the other
     * vanilla atlases (banners, beds, chests, shields, signs, shulker boxes, armour trims, decorated pots) get none.
     * Atlases of other mods keep 1.21.1's levels.
     */
    public static int atlasMipLevel(ResourceLocation atlas, int mipLevel) {
        if (FRender.atlasMipmaps() && "minecraft".equals(atlas.getNamespace()) && !TextureAtlas.LOCATION_BLOCKS.equals(atlas)) {
            return 0;
        }
        return mipLevel;
    }
}
