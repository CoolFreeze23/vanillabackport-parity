package com.coolfreeze23.vbparity.lclient.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.data.ModelData;

/** Native 26.2 BlockModelRenderState.setupModel render type for the block a sulfur cube holds. */
public final class NativeSulfurCube {
    private NativeSulfurCube() {
    }

    /**
     * Native: translucentBlockItemSheet (1.21.1 translucentItemSheet, item-entity translucent with culling) when the
     * model has translucent parts, else cutoutBlockItemSheet (1.21.1 cutoutBlockSheet, cutout with culling).
     */
    public static RenderType blockRenderType(BlockState state) {
        BakedModel model = Minecraft.getInstance().getBlockRenderer().getBlockModel(state);
        boolean translucent = model.getRenderTypes(state, RandomSource.create(42L), ModelData.EMPTY).contains(RenderType.translucent());
        return translucent ? Sheets.translucentItemSheet() : Sheets.cutoutBlockSheet();
    }
}
