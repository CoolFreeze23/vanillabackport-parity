package com.coolfreeze23.vbparity.frender.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

/**
 * Native StuckInBodyLayer placement: the part is drawn from head, body, arms and legs only (no overlay layers, ears or
 * cloak); stingers sit on the cube surface (one extra {@code nextInt(3)} picks the axis that is snapped onto a face) and
 * use the native BeeStingerModel, two crossed 2x1 planes on a 16x16 texture drawn with the culled cutout entity type.
 */
public final class NativeStuckItems {
    public static final ResourceLocation STINGER_TEXTURE = ResourceLocation.fromNamespaceAndPath("vbparity", "textures/entity/bee/bee_stinger.png");
    private static ModelPart stinger;

    private NativeStuckItems() {
    }

    public static ModelPart bodyPart(PlayerModel<?> model, RandomSource random) {
        int i = random.nextInt(6);
        if (i == 0) {
            return model.head;
        } else if (i == 1) {
            return model.body;
        } else if (i == 2) {
            return model.leftArm;
        } else if (i == 3) {
            return model.rightArm;
        } else if (i == 4) {
            return model.leftLeg;
        }
        return model.rightLeg;
    }

    public static float snapToFace(float value) {
        return value > 0.5F ? 1.0F : 0.5F;
    }

    /** Places the pose at the native point and returns the direction (x, y, z) the item points along. */
    public static float[] place(PoseStack poseStack, PlayerModel<?> model, RandomSource random, boolean onSurface) {
        ModelPart part = bodyPart(model, random);
        ModelPart.Cube cube = part.getRandomCube(random);
        part.translateAndRotate(poseStack);
        float midX = random.nextFloat();
        float midY = random.nextFloat();
        float midZ = random.nextFloat();
        if (onSurface) {
            int plane = random.nextInt(3);
            if (plane == 0) {
                midX = snapToFace(midX);
            } else if (plane == 1) {
                midY = snapToFace(midY);
            } else {
                midZ = snapToFace(midZ);
            }
        }
        poseStack.translate(Mth.lerp(midX, cube.minX, cube.maxX) / 16.0F, Mth.lerp(midY, cube.minY, cube.maxY) / 16.0F,
            Mth.lerp(midZ, cube.minZ, cube.maxZ) / 16.0F);
        return new float[] {-(midX * 2.0F - 1.0F), -(midY * 2.0F - 1.0F), -(midZ * 2.0F - 1.0F)};
    }

    public static void renderStinger(PoseStack poseStack, MultiBufferSource buffer, int light, float x, float y, float z) {
        float xz = Mth.sqrt(x * x + z * z);
        float yRot = (float) (Math.atan2(x, z) * 180.0F / (float) Math.PI);
        float xRot = (float) (Math.atan2(y, xz) * 180.0F / (float) Math.PI);
        poseStack.mulPose(Axis.YP.rotationDegrees(yRot - 90.0F));
        poseStack.mulPose(Axis.ZP.rotationDegrees(xRot));
        stinger().render(poseStack, buffer.getBuffer(RenderType.entityCutout(STINGER_TEXTURE)), light, OverlayTexture.NO_OVERLAY);
    }

    private static ModelPart stinger() {
        if (stinger == null) {
            MeshDefinition mesh = new MeshDefinition();
            PartDefinition root = mesh.getRoot();
            CubeListBuilder cross = CubeListBuilder.create().texOffs(0, 0).addBox(-1.0F, -0.5F, 0.0F, 2.0F, 1.0F, 0.0F);
            root.addOrReplaceChild("cross_1", cross, PartPose.rotation((float) (Math.PI / 4), 0.0F, 0.0F));
            root.addOrReplaceChild("cross_2", cross, PartPose.rotation((float) (Math.PI * 3.0 / 4.0), 0.0F, 0.0F));
            stinger = LayerDefinition.create(mesh, 16, 16).bakeRoot();
        }
        return stinger;
    }
}
