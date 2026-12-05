package com.coolfreeze23.vbparity.lclient.client;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.model.IQuadTransformer;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Native 26.2 dropped-item layout (ItemEntityRenderer + ItemStackRenderState.getModelBoundingBox): the box of every quad
 * vertex after the ground transform and the -0.5 model offset. The item hovers {@code -minY + 1/16} above the entity
 * (plus the bob); a cluster whose box is deeper than 1/16 scatters by up to 0.15 on every axis, a flatter one is fanned
 * out along z by 1.5 x its depth with x/y jitter of up to 0.075. 1.21.1 used a fixed lift of 0.25 x the ground scale and
 * chose by isGui3d with a fixed 0.09375 step. Models drawn by a block-entity-style renderer have no quads here; they keep
 * the 1.21.1 layout (native measures them from the special renderer's own extents).
 */
public final class NativeDroppedItem {
    private static final float MIN_HOVER = 0.0625F;
    private static final float FLAT_DEPTH = 0.0625F;
    private static final Map<BakedModel, Optional<AABB>> BOUNDS = new WeakHashMap<>();

    private NativeDroppedItem() {
    }

    public static void clearCache() {
        synchronized (BOUNDS) {
            BOUNDS.clear();
        }
    }

    /** The native model bounding box, or null when the model has no quads (custom renderers). */
    @Nullable
    public static AABB bounds(BakedModel model, ItemStack stack) {
        if (model.isCustomRenderer()) {
            return null;
        }
        synchronized (BOUNDS) {
            Optional<AABB> cached = BOUNDS.get(model);
            if (cached == null) {
                cached = Optional.ofNullable(compute(model, stack));
                BOUNDS.put(model, cached);
            }
            return cached.orElse(null);
        }
    }

    @Nullable
    private static AABB compute(BakedModel model, ItemStack stack) {
        PoseStack pose = new PoseStack();
        BakedModel transformed = model.applyTransform(ItemDisplayContext.GROUND, pose, false);
        pose.translate(-0.5F, -0.5F, -0.5F);
        Matrix4f matrix = pose.last().pose();
        Vector3f scratch = new Vector3f();
        double minX = Double.POSITIVE_INFINITY, minY = Double.POSITIVE_INFINITY, minZ = Double.POSITIVE_INFINITY;
        double maxX = Double.NEGATIVE_INFINITY, maxY = Double.NEGATIVE_INFINITY, maxZ = Double.NEGATIVE_INFINITY;
        boolean any = false;
        RandomSource random = RandomSource.create();
        for (BakedModel pass : transformed.getRenderPasses(stack, true)) {
            for (int side = -1; side < 6; side++) {
                Direction direction = side < 0 ? null : Direction.from3DDataValue(side);
                random.setSeed(42L);
                for (BakedQuad quad : pass.getQuads(null, direction, random, ModelData.EMPTY, null)) {
                    int[] vertices = quad.getVertices();
                    for (int v = 0; v < 4; v++) {
                        int at = v * IQuadTransformer.STRIDE + IQuadTransformer.POSITION;
                        scratch.set(Float.intBitsToFloat(vertices[at]), Float.intBitsToFloat(vertices[at + 1]), Float.intBitsToFloat(vertices[at + 2]));
                        scratch.mulPosition(matrix);
                        minX = Math.min(minX, scratch.x);
                        minY = Math.min(minY, scratch.y);
                        minZ = Math.min(minZ, scratch.z);
                        maxX = Math.max(maxX, scratch.x);
                        maxY = Math.max(maxY, scratch.y);
                        maxZ = Math.max(maxZ, scratch.z);
                        any = true;
                    }
                }
            }
        }
        return any ? new AABB(minX, minY, minZ, maxX, maxY, maxZ) : null;
    }

    /** Native lift above the entity position: -minY + 1/16. */
    public static float lift(AABB box) {
        return -((float) box.minY) + MIN_HOVER;
    }

    /** Native ItemEntityRenderer.submitMultipleFromCount, drawing through the 1.21.1 item renderer (NeoForge spread hook kept). */
    public static void renderCluster(ItemRenderer itemRenderer, PoseStack pose, MultiBufferSource buffers, int light, ItemStack stack, BakedModel model,
                                     RandomSource random, int amount, AABB box) {
        boolean spread = IClientItemExtensions.of(stack).shouldSpreadAsEntity(stack);
        float depth = (float) box.getZsize();
        if (depth > FLAT_DEPTH) {
            itemRenderer.render(stack, ItemDisplayContext.GROUND, false, pose, buffers, light, OverlayTexture.NO_OVERLAY, model);
            for (int i = 1; i < amount; i++) {
                pose.pushPose();
                if (spread) {
                    float xo = (random.nextFloat() * 2.0F - 1.0F) * 0.15F;
                    float yo = (random.nextFloat() * 2.0F - 1.0F) * 0.15F;
                    float zo = (random.nextFloat() * 2.0F - 1.0F) * 0.15F;
                    pose.translate(xo, yo, zo);
                }
                itemRenderer.render(stack, ItemDisplayContext.GROUND, false, pose, buffers, light, OverlayTexture.NO_OVERLAY, model);
                pose.popPose();
            }
        } else {
            float offsetZ = depth * 1.5F;
            pose.translate(0.0F, 0.0F, -(offsetZ * (amount - 1) / 2.0F));
            itemRenderer.render(stack, ItemDisplayContext.GROUND, false, pose, buffers, light, OverlayTexture.NO_OVERLAY, model);
            pose.translate(0.0F, 0.0F, offsetZ);
            for (int i = 1; i < amount; i++) {
                pose.pushPose();
                if (spread) {
                    float xo = (random.nextFloat() * 2.0F - 1.0F) * 0.15F * 0.5F;
                    float yo = (random.nextFloat() * 2.0F - 1.0F) * 0.15F * 0.5F;
                    pose.translate(xo, yo, 0.0F);
                }
                itemRenderer.render(stack, ItemDisplayContext.GROUND, false, pose, buffers, light, OverlayTexture.NO_OVERLAY, model);
                pose.popPose();
                pose.translate(0.0F, 0.0F, offsetZ);
            }
        }
    }
}
