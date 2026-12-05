package com.coolfreeze23.vbparity.frender.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexMultiConsumer;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.ItemRenderer;
import org.joml.Matrix4f;

/**
 * FIN-RENDER-05: the current game's RenderTypes.entityGlint(), used for shields, held/inventory tridents and thrown
 * tridents: the item glint texture with the 0.5 texture scale (TextureTransform.ENTITY_GLINT_TEXTURING). 1.21.1 drew
 * shields with the item glint (scale 8) and tridents with the entity glint texture at scale 0.16.
 */
public final class NativeGlint extends RenderType {
    private NativeGlint() {
        super("vbp_unused", DefaultVertexFormat.POSITION, VertexFormat.Mode.QUADS, 0, false, false, () -> {
        }, () -> {
        });
    }

    public static final RenderType ENTITY_GLINT = create(
        "vbp_native_entity_glint",
        DefaultVertexFormat.POSITION_TEX,
        VertexFormat.Mode.QUADS,
        1536,
        RenderType.CompositeState.builder()
            .setShaderState(RENDERTYPE_GLINT_SHADER)
            .setTextureState(new TextureStateShard(ItemRenderer.ENCHANTED_GLINT_ITEM, true, false))
            .setWriteMaskState(COLOR_WRITE)
            .setCullState(NO_CULL)
            .setDepthTestState(EQUAL_DEPTH_TEST)
            .setTransparencyState(GLINT_TRANSPARENCY)
            .setTexturingState(new TexturingStateShard("vbp_entity_glint_texturing", () -> nativeGlintTexturing(0.5F), RenderSystem::resetTextureMatrix))
            .createCompositeState(false));

    /** RenderStateShard.setupGlintTexturing (private in 1.21.1). */
    private static void nativeGlintTexturing(float scale) {
        long millis = (long) (Util.getMillis() * Minecraft.getInstance().options.glintSpeed().get() * 8.0);
        float layerOffset0 = (float) (millis % 110000L) / 110000.0F;
        float layerOffset1 = (float) (millis % 30000L) / 30000.0F;
        Matrix4f matrix = new Matrix4f().translation(-layerOffset0, layerOffset1, 0.0F);
        matrix.rotateZ((float) (Math.PI / 18)).scale(scale);
        RenderSystem.setTextureMatrix(matrix);
    }

    /** ItemRenderer.getFoilBufferDirect with the native entity glint. */
    public static VertexConsumer foilBuffer(MultiBufferSource buffer, RenderType renderType, boolean withGlint) {
        return withGlint ? VertexMultiConsumer.create(buffer.getBuffer(ENTITY_GLINT), buffer.getBuffer(renderType)) : buffer.getBuffer(renderType);
    }
}
