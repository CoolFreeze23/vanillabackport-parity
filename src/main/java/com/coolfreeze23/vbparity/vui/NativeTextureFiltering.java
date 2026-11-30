package com.coolfreeze23.vbparity.vui;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.vclient.Switch;
import com.coolfreeze23.vbparity.vui.mixin.client.TextureAtlasAccessor;
import com.coolfreeze23.vbparity.vui.options.NativeOptionEnums.TextureFilteringMethod;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.AbstractTexture;
import org.lwjgl.opengl.GL;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL33;
import org.lwjgl.opengl.GLCapabilities;

/**
 * Native chunk-section texture sampling (26.2 LevelRenderer chunkLayerSampler + terrain.fsh): the block atlas is read
 * through a sampler with linear magnification and trilinear mip filtering (anisotropic with "Anisotropic" filtering),
 * and the terrain shader turns that back into crisp texels with an anti-aliased edge ("None") or rotated-grid
 * supersampling ("RGSS"). Only while chunk sections are drawn with a shader that has the native sampling code; every
 * other draw keeps 1.21.1's nearest sampling.
 */
public final class NativeTextureFiltering {
    private NativeTextureFiltering() {
    }

    private static final int GL_TEXTURE_MAX_ANISOTROPY = 0x84FE;
    private static final int GL_MAX_TEXTURE_MAX_ANISOTROPY = 0x84FF;
    private static int sampler;
    private static int samplerAnisotropy = -1;
    private static int maxAnisotropy = -1;
    private static boolean bound;

    public static boolean on() {
        return Switch.on(ParityConfig.NATIVE_TEXTURE_FILTERING);
    }

    public static void resetSampler() {
        samplerAnisotropy = -1;
    }

    private static boolean supported() {
        GLCapabilities caps = GL.getCapabilities();
        return caps.OpenGL33 || caps.GL_ARB_sampler_objects;
    }

    public static int maxSupportedAnisotropy() {
        if (maxAnisotropy < 0) {
            GLCapabilities caps = GL.getCapabilities();
            if (caps.GL_EXT_texture_filter_anisotropic || caps.GL_ARB_texture_filter_anisotropic || caps.OpenGL46) {
                maxAnisotropy = Math.max(1, (int) GL11.glGetFloat(GL_MAX_TEXTURE_MAX_ANISOTROPY));
            } else {
                maxAnisotropy = 1;
            }
        }
        return maxAnisotropy;
    }

    /** Called when a chunk layer starts drawing (after the shader is applied). */
    public static void begin(ShaderInstance shader) {
        if (!on() || shader == null || shader.getUniform("VbpTerrainSampling") == null || !supported()) {
            return;
        }
        TextureFilteringMethod method = NativeOptions.TEXTURE_FILTERING.get();
        int anisotropy = method == TextureFilteringMethod.ANISOTROPIC ? NativeOptions.maxAnisotropyValue() : 1;
        if (sampler == 0 || samplerAnisotropy != anisotropy) {
            if (sampler == 0) {
                sampler = GL33.glGenSamplers();
            }
            GL33.glSamplerParameteri(sampler, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
            GL33.glSamplerParameteri(sampler, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
            GL33.glSamplerParameteri(sampler, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR_MIPMAP_LINEAR);
            GL33.glSamplerParameteri(sampler, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
            GL33.glSamplerParameterf(sampler, GL_TEXTURE_MAX_ANISOTROPY, Math.max(1, anisotropy));
            samplerAnisotropy = anisotropy;
        }
        TextureAtlas atlas = Minecraft.getInstance().getModelManager().getAtlas(TextureAtlas.LOCATION_BLOCKS);
        TextureAtlasAccessor size = (TextureAtlasAccessor) atlas;
        if (size.vbp$width() <= 0 || RenderSystem.getShaderTexture(0) != ((AbstractTexture) atlas).getId()) {
            return;
        }
        GL33.glBindSampler(0, sampler);
        bound = true;
        com.mojang.blaze3d.shaders.Uniform textureSize = shader.getUniform("VbpTextureSize");
        com.mojang.blaze3d.shaders.Uniform sampling = shader.getUniform("VbpTerrainSampling");
        if (textureSize != null) {
            textureSize.set((float) size.vbp$width(), (float) size.vbp$height());
            textureSize.upload();
        }
        sampling.set(method == TextureFilteringMethod.RGSS ? 2 : 1);
        sampling.upload();
    }

    /** Called when the chunk layer is done: 1.21.1 sampling for everything else. */
    public static void end(ShaderInstance shader) {
        if (bound) {
            GL33.glBindSampler(0, 0);
            bound = false;
            com.mojang.blaze3d.shaders.Uniform sampling = shader != null ? shader.getUniform("VbpTerrainSampling") : null;
            if (sampling != null) {
                sampling.set(0);
                sampling.upload();
            }
        }
    }
}
