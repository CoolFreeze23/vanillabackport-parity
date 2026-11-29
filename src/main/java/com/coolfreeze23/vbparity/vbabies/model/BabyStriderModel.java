package com.coolfreeze23.vbparity.vbabies.model;

import com.coolfreeze23.vbparity.vbabies.NativeBabyModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.monster.Strider;

/** Native 26.2 BabyStriderModel (32x32) with StriderModel animation and the baby custom animations. */
public class BabyStriderModel extends NativeBabyModel<Strider> {
    private final ModelPart rightLeg;
    private final ModelPart leftLeg;
    private final ModelPart body;
    private final ModelPart frontBristle;
    private final ModelPart middleBristle;
    private final ModelPart bottomBristle;

    public BabyStriderModel(ModelPart root) {
        super(root);
        this.rightLeg = root.getChild("right_leg");
        this.leftLeg = root.getChild("left_leg");
        this.body = root.getChild("body");
        this.frontBristle = this.body.getChild("bristle2");
        this.middleBristle = this.body.getChild("bristle1");
        this.bottomBristle = this.body.getChild("bristle0");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body",
            CubeListBuilder.create().texOffs(0, 0).addBox(-3.5F, -3.75F, -4.0F, 7.0F, 7.0F, 8.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 16.75F, 0.0F));
        root.addOrReplaceChild("right_leg",
            CubeListBuilder.create().texOffs(0, 24).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 4.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offset(-1.5F, 20.0F, 0.0F));
        root.addOrReplaceChild("left_leg",
            CubeListBuilder.create().texOffs(8, 24).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 4.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offset(1.5F, 20.0F, 0.0F));
        body.addOrReplaceChild("bristle0",
            CubeListBuilder.create().texOffs(0, 21).addBox(-3.5F, -2.5F, 0.0F, 7.0F, 3.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -4.25F, 2.0F));
        body.addOrReplaceChild("bristle1",
            CubeListBuilder.create().texOffs(0, 18).addBox(-3.5F, -2.5F, 0.0F, 7.0F, 3.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -4.25F, 0.0F));
        body.addOrReplaceChild("bristle2",
            CubeListBuilder.create().texOffs(0, 15).addBox(-3.5F, -2.5F, 0.0F, 7.0F, 3.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -4.25F, -2.0F));
        return LayerDefinition.create(mesh, 32, 32);
    }

    @Override
    public void setupAnim(Strider strider, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        this.reset();
        float pos = limbSwing;
        float speed = Math.min(limbSwingAmount, 0.25F);
        if (!strider.isVehicle()) {
            this.body.xRot = headPitch * (float) (Math.PI / 180.0);
            this.body.yRot = netHeadYaw * (float) (Math.PI / 180.0);
        } else {
            this.body.xRot = 0.0F;
            this.body.yRot = 0.0F;
        }
        this.body.zRot = 0.1F * Mth.sin(pos * 1.5F) * 4.0F * speed;
        this.leftLeg.xRot = Mth.sin(pos * 1.5F * 0.5F) * 2.0F * speed;
        this.rightLeg.xRot = Mth.sin(pos * 1.5F * 0.5F + (float) Math.PI) * 2.0F * speed;
        this.leftLeg.zRot = (float) (Math.PI / 18) * Mth.cos(pos * 1.5F * 0.5F) * speed;
        this.rightLeg.zRot = (float) (Math.PI / 18) * Mth.cos(pos * 1.5F * 0.5F + (float) Math.PI) * speed;
        // BabyStriderModel.customAnimations
        this.body.y = 17.25F;
        this.body.y = this.body.y - 1.0F * Mth.cos(pos * 1.5F) * 2.0F * speed;
        this.leftLeg.y = 20.0F + 2.0F * Mth.sin(pos * 1.5F * 0.5F + (float) Math.PI) * 2.0F * speed;
        this.rightLeg.y = 20.0F + 2.0F * Mth.sin(pos * 1.5F * 0.5F) * 2.0F * speed;
        float bristleFlow = Mth.cos(pos * 1.5F + (float) Math.PI) * speed;
        this.frontBristle.xRot += bristleFlow * 0.6F;
        this.middleBristle.xRot += bristleFlow * 1.2F;
        this.bottomBristle.xRot += bristleFlow * 1.3F;
        this.frontBristle.xRot += 0.1F * Mth.sin(ageInTicks * 0.4F);
        this.middleBristle.xRot += 0.1F * Mth.sin(ageInTicks * 0.2F);
        this.bottomBristle.xRot += 0.05F * Mth.sin(ageInTicks * -0.4F);
    }
}
