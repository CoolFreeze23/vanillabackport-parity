package com.coolfreeze23.vbparity.vui;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.OptionalDouble;
import net.minecraft.client.renderer.RenderType;

/** Native 26.2 RenderTypes.SECONDARY_BLOCK_OUTLINE: 7 px black lines drawn where the outline is behind geometry. */
public final class VuiRenderTypes extends RenderType {
    private VuiRenderTypes() {
        super("vbp_unused", DefaultVertexFormat.POSITION, VertexFormat.Mode.LINES, 0, false, false, () -> {
        }, () -> {
        });
    }

    public static final RenderType SECONDARY_BLOCK_OUTLINE = create(
        "vbp_secondary_block_outline",
        DefaultVertexFormat.POSITION_COLOR_NORMAL,
        VertexFormat.Mode.LINES,
        1536,
        RenderType.CompositeState.builder()
            .setShaderState(RENDERTYPE_LINES_SHADER)
            .setLineState(new LineStateShard(OptionalDouble.of(7.0)))
            .setLayeringState(VIEW_OFFSET_Z_LAYERING)
            .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
            .setOutputState(ITEM_ENTITY_TARGET)
            .setWriteMaskState(COLOR_WRITE)
            .setDepthTestState(new DepthTestStateShard(">=", 518))
            .setCullState(NO_CULL)
            .createCompositeState(false));
}
