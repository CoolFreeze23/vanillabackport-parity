package com.coolfreeze23.vbparity.vbabies.model;

import com.coolfreeze23.vbparity.vbabies.NativeBabyModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.animal.Panda;

/** Native 26.2 BabyPandaModel (64x64) with PandaModel animation and the baby animateSitting override. */
public class BabyPandaModel extends NativeBabyModel<Panda> {
    private final ModelPart head;
    private final ModelPart body;
    private final ModelPart rightHindLeg;
    private final ModelPart leftHindLeg;
    private final ModelPart rightFrontLeg;
    private final ModelPart leftFrontLeg;

    public BabyPandaModel(ModelPart root) {
        super(root);
        this.head = root.getChild("head");
        this.body = root.getChild("body");
        this.rightHindLeg = root.getChild("right_hind_leg");
        this.leftHindLeg = root.getChild("left_hind_leg");
        this.rightFrontLeg = root.getChild("right_front_leg");
        this.leftFrontLeg = root.getChild("left_front_leg");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 11).addBox(-4.5F, -3.5F, -5.5F, 9.0F, 7.0F, 11.0F), PartPose.offset(0.0F, 18.5F, 2.5F));
        root.addOrReplaceChild(
            "head",
            CubeListBuilder.create()
                .texOffs(0, 0).addBox(-3.5F, -3.0F, -5.0F, 7.0F, 6.0F, 5.0F)
                .texOffs(24, 6).addBox(-2.0F, 1.0F, -6.0F, 4.0F, 2.0F, 1.0F)
                .texOffs(24, 0).addBox(-4.5F, -4.0F, -3.5F, 3.0F, 3.0F, 1.0F)
                .texOffs(33, 0).addBox(1.5F, -4.0F, -3.5F, 3.0F, 3.0F, 1.0F),
            PartPose.offset(0.0F, 19.0F, -3.0F)
        );
        root.addOrReplaceChild("right_hind_leg", CubeListBuilder.create().texOffs(0, 34).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 2.0F, 3.0F), PartPose.offset(-3.0F, 22.0F, 6.5F));
        root.addOrReplaceChild("left_hind_leg", CubeListBuilder.create().texOffs(12, 34).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 2.0F, 3.0F), PartPose.offset(3.0F, 22.0F, 6.5F));
        root.addOrReplaceChild("right_front_leg", CubeListBuilder.create().texOffs(0, 29).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 2.0F, 3.0F), PartPose.offset(-3.0F, 22.0F, -1.5F));
        root.addOrReplaceChild("left_front_leg", CubeListBuilder.create().texOffs(12, 29).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 2.0F, 3.0F), PartPose.offset(3.0F, 22.0F, -1.5F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void setupAnim(Panda panda, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        this.reset();
        quadruped(this.head, this.rightHindLeg, this.leftHindLeg, this.rightFrontLeg, this.leftFrontLeg, limbSwing, limbSwingAmount, netHeadYaw, headPitch);
        float pt = this.partialTick;
        boolean unhappy = panda.getUnhappyCounter() > 0;
        float sitAmount = panda.getSitAmount(pt);
        float lieOnBack = panda.getLieOnBackAmount(pt);
        // Native PandaRenderer.extractRenderState: babies never roll.
        float roll = 0.0F;
        if (unhappy) {
            this.head.yRot = 0.35F * Mth.sin(0.6F * ageInTicks);
            this.head.zRot = 0.35F * Mth.sin(0.6F * ageInTicks);
            this.rightFrontLeg.xRot = -0.75F * Mth.sin(0.3F * ageInTicks);
            this.leftFrontLeg.xRot = 0.75F * Mth.sin(0.3F * ageInTicks);
        } else {
            this.head.zRot = 0.0F;
        }
        if (panda.isSneezing()) {
            int sneezeTime = panda.getSneezeCounter();
            if (sneezeTime < 15) {
                this.head.xRot = (float) (-Math.PI / 4) * sneezeTime / 14.0F;
            } else if (sneezeTime < 20) {
                float internal = (sneezeTime - 15) / 5;
                this.head.xRot = (float) (-Math.PI / 4) + (float) (Math.PI / 4) * internal;
            }
        }
        if (sitAmount > 0.0F) {
            this.body.xRot = rotLerpRad(sitAmount, this.body.xRot, (float) (Math.PI / 18));
            this.body.z = Mth.lerp(sitAmount, this.body.z, -1.5F);
            this.head.z = Mth.lerp(sitAmount, this.head.z, -11.5F);
            this.head.y = Mth.lerp(sitAmount, this.head.y, 17.5F);
            this.rightFrontLeg.z = Mth.lerp(sitAmount, this.rightFrontLeg.z, -5.0F);
            this.leftFrontLeg.z = Mth.lerp(sitAmount, this.leftFrontLeg.z, -5.0F);
            this.rightHindLeg.z = Mth.lerp(sitAmount, this.rightHindLeg.z, 3.0F);
            this.leftHindLeg.z = Mth.lerp(sitAmount, this.leftHindLeg.z, 3.0F);
            this.rightFrontLeg.zRot = -0.27079642F;
            this.leftFrontLeg.zRot = 0.27079642F;
            this.rightHindLeg.zRot = 0.5707964F;
            this.leftHindLeg.zRot = -0.5707964F;
            if (panda.isEating()) {
                this.head.xRot = (float) (Math.PI / 2) + 0.2F * Mth.sin(ageInTicks * 0.6F);
                this.rightFrontLeg.xRot = -0.4F - 0.2F * Mth.sin(ageInTicks * 0.6F);
                this.leftFrontLeg.xRot = -0.4F - 0.2F * Mth.sin(ageInTicks * 0.6F);
            }
            if (panda.isScared()) {
                this.head.xRot = 2.1707964F;
                this.rightFrontLeg.xRot = -0.9F;
                this.leftFrontLeg.xRot = -0.9F;
            }
        } else {
            this.rightHindLeg.zRot = 0.0F;
            this.leftHindLeg.zRot = 0.0F;
            this.rightFrontLeg.zRot = 0.0F;
            this.leftFrontLeg.zRot = 0.0F;
        }
        if (lieOnBack > 0.0F) {
            this.rightHindLeg.xRot = -0.6F * Mth.sin(ageInTicks * 0.15F);
            this.leftHindLeg.xRot = 0.6F * Mth.sin(ageInTicks * 0.15F);
            this.rightFrontLeg.xRot = 0.3F * Mth.sin(ageInTicks * 0.25F);
            this.leftFrontLeg.xRot = -0.3F * Mth.sin(ageInTicks * 0.25F);
            this.head.xRot = rotLerpRad(lieOnBack, this.head.xRot, (float) (Math.PI / 2));
        }
        if (roll > 0.0F) {
            this.head.xRot = rotLerpRad(roll, this.head.xRot, 2.0561945F);
        }
    }
}
