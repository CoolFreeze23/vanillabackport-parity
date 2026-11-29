package com.coolfreeze23.vbparity.vbabies.model;

import com.coolfreeze23.vbparity.variants.client.model.BabyCatModel;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.OcelotModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.animal.Ocelot;

/**
 * Native 26.2 BabyOcelotModel: the BabyFelineModel mesh (the same one the add-on ports for kittens) with the
 * AbstractFelineModel animation at ageScale 0.5. Ocelots never sit or lie down.
 */
public class BabyOcelotModel extends OcelotModel<Ocelot> {
    private static final float AGE_SCALE = 0.5F;
    private final ModelPart root;
    private boolean crouching;
    private boolean sprinting;

    public BabyOcelotModel(ModelPart root) {
        super(root);
        this.root = root;
    }

    public static LayerDefinition createBodyLayer() {
        return BabyCatModel.createBodyLayer();
    }

    @Override
    public void prepareMobModel(Ocelot entity, float limbSwing, float limbSwingAmount, float partialTick) {
        this.crouching = entity.isCrouching();
        this.sprinting = entity.isSprinting();
    }

    @Override
    public void setupAnim(Ocelot entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        this.root.getAllParts().forEach(ModelPart::resetPose);
        if (this.crouching) {
            this.body.y += 1.0F * AGE_SCALE;
            this.head.y += 2.0F * AGE_SCALE;
            this.tail1.y += 1.0F * AGE_SCALE;
            this.tail2.y += -4.0F * AGE_SCALE;
            this.tail2.z += 2.0F * AGE_SCALE;
            this.tail1.xRot = (float) (Math.PI / 2);
            this.tail2.xRot = (float) (Math.PI / 2);
        } else if (this.sprinting) {
            this.tail2.y = this.tail1.y;
            this.tail2.z += 2.0F * AGE_SCALE;
            this.tail1.xRot = (float) (Math.PI / 2);
            this.tail2.xRot = (float) (Math.PI / 2);
        }
        this.head.xRot = headPitch * (float) (Math.PI / 180.0);
        this.head.yRot = netHeadYaw * (float) (Math.PI / 180.0);
        float speed = limbSwingAmount;
        float pos = limbSwing;
        if (this.sprinting) {
            this.leftHindLeg.xRot = Mth.cos(pos * 0.6662F) * speed;
            this.rightHindLeg.xRot = Mth.cos(pos * 0.6662F + 0.3F) * speed;
            this.leftFrontLeg.xRot = Mth.cos(pos * 0.6662F + (float) Math.PI + 0.3F) * speed;
            this.rightFrontLeg.xRot = Mth.cos(pos * 0.6662F + (float) Math.PI) * speed;
            this.tail2.xRot = 1.7278761F + (float) (Math.PI / 10) * Mth.cos(pos) * speed;
        } else {
            this.leftHindLeg.xRot = Mth.cos(pos * 0.6662F) * speed;
            this.rightHindLeg.xRot = Mth.cos(pos * 0.6662F + (float) Math.PI) * speed;
            this.leftFrontLeg.xRot = Mth.cos(pos * 0.6662F + (float) Math.PI) * speed;
            this.rightFrontLeg.xRot = Mth.cos(pos * 0.6662F) * speed;
            if (!this.crouching) {
                this.tail2.xRot = 1.7278761F + (float) (Math.PI / 4) * Mth.cos(pos) * speed;
            } else {
                this.tail2.xRot = 1.7278761F + 0.47123894F * Mth.cos(pos) * speed;
            }
        }
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, int color) {
        this.headParts().forEach(part -> part.render(poseStack, buffer, packedLight, packedOverlay, color));
        this.bodyParts().forEach(part -> part.render(poseStack, buffer, packedLight, packedOverlay, color));
    }
}
