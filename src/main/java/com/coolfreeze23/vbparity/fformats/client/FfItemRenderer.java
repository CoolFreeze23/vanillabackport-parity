package com.coolfreeze23.vbparity.fformats.client;

import com.coolfreeze23.vbparity.fformats.format.Resolved;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.MatrixUtil;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.util.FastColor;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HalfTransparentBlock;
import net.minecraft.world.level.block.StainedGlassPaneBlock;
import net.neoforged.neoforge.client.ClientHooks;

/**
 * Native ItemStackRenderState.submit on the 1.21.1 item pipeline: every layer is drawn with its own display transform
 * (from its model), then its definition transform, its tints (no ItemColors) and its own glint; special layers go to
 * {@link SpecialRenderers}. Render types and the glint buffers stay 1.21.1's.
 */
public final class FfItemRenderer {
    private static final RandomSource RANDOM = RandomSource.create();

    private FfItemRenderer() {
    }

    public static void render(ItemRenderer itemRenderer, FfStackModel model, ItemStack stack, ItemDisplayContext context, boolean leftHand,
                              PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Resolved resolved = model.resolve(context);
        for (Resolved.Layer layer : resolved.layers) {
            pose.pushPose();
            switch (layer.kind()) {
                case MODEL, MISSING -> {
                    BakedModel baked = ItemDefinitions.model(layer.kind() == Resolved.Kind.MISSING ? null : layer.model());
                    BakedModel moved = ClientHooks.handleCameraTransforms(pose, baked, context, leftHand);
                    pose.translate(-0.5F, -0.5F, -0.5F);
                    pose.mulPose(layer.transform());
                    renderQuads(moved, stack, context, pose, buffers, light, overlay, layer.tints(), layer.foil());
                }
                case SPECIAL -> {
                    BakedModel base = ItemDefinitions.model(layer.model());
                    ClientHooks.handleCameraTransforms(pose, base, context, leftHand);
                    pose.translate(-0.5F, -0.5F, -0.5F);
                    if (!SpecialRenderers.ownTransform(layer.special().model())) {
                        pose.mulPose(layer.transform());
                    }
                    if (!SpecialRenderers.render(layer.special().model(), layer.argument(), stack, context, pose, buffers, light, overlay,
                        layer.foil() != Resolved.Foil.NONE)) {
                        renderQuads(Minecraft.getInstance().getModelManager().getMissingModel(), stack, context, pose, buffers, light, overlay,
                            new int[0], Resolved.Foil.NONE);
                    }
                }
                case LEGACY -> {
                    ItemStack selected = layer.legacyStack();
                    LivingEntity living = model.owner instanceof LivingEntity l ? l : null;
                    BakedModel legacy = itemRenderer.getModel(selected, model.level, living, model.seed);
                    itemRenderer.render(selected, context, leftHand, pose, buffers, light, overlay, legacy);
                }
            }
            pose.popPose();
        }
    }

    /** 1.21.1 ItemRenderer.render's quad pass for one layer, with native tints and glint. */
    private static void renderQuads(BakedModel model, ItemStack stack, ItemDisplayContext context, PoseStack pose, MultiBufferSource buffers,
                                    int light, int overlay, int[] tints, Resolved.Foil foil) {
        boolean direct;
        if (context != ItemDisplayContext.GUI && !context.firstPerson() && stack.getItem() instanceof BlockItem blockItem) {
            Block block = blockItem.getBlock();
            direct = !(block instanceof HalfTransparentBlock) && !(block instanceof StainedGlassPaneBlock);
        } else {
            direct = true;
        }
        boolean glint = foil != Resolved.Foil.NONE;
        for (BakedModel pass : model.getRenderPasses(stack, direct)) {
            for (RenderType type : pass.getRenderTypes(stack, direct)) {
                VertexConsumer consumer;
                if (foil == Resolved.Foil.SPECIAL) {
                    PoseStack.Pose decal = pose.last().copy();
                    if (context == ItemDisplayContext.GUI) {
                        MatrixUtil.mulComponentWise(decal.pose(), 0.5F);
                    } else if (context.firstPerson()) {
                        MatrixUtil.mulComponentWise(decal.pose(), 0.75F);
                    }
                    consumer = ItemRenderer.getCompassFoilBuffer(buffers, type, decal);
                } else if (direct) {
                    consumer = ItemRenderer.getFoilBufferDirect(buffers, type, true, glint);
                } else {
                    consumer = ItemRenderer.getFoilBuffer(buffers, type, true, glint);
                }
                for (Direction direction : Direction.values()) {
                    RANDOM.setSeed(42L);
                    putQuads(pose, consumer, pass.getQuads(null, direction, RANDOM), light, overlay, tints);
                }
                RANDOM.setSeed(42L);
                putQuads(pose, consumer, pass.getQuads(null, null, RANDOM), light, overlay, tints);
            }
        }
    }

    /** Native ItemFeatureRenderer.getLayerColorSafe: a tinted quad takes tints[tintIndex], -1 (white) past the list. */
    private static void putQuads(PoseStack pose, VertexConsumer consumer, List<BakedQuad> quads, int light, int overlay, int[] tints) {
        PoseStack.Pose last = pose.last();
        for (BakedQuad quad : quads) {
            int color = -1;
            if (quad.isTinted()) {
                int index = quad.getTintIndex();
                color = index >= 0 && index < tints.length ? tints[index] : -1;
            }
            float a = FastColor.ARGB32.alpha(color) / 255.0F;
            float r = FastColor.ARGB32.red(color) / 255.0F;
            float g = FastColor.ARGB32.green(color) / 255.0F;
            float b = FastColor.ARGB32.blue(color) / 255.0F;
            consumer.putBulkData(last, quad, r, g, b, a, light, overlay, true);
        }
    }
}
