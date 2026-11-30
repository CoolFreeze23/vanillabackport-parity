package com.coolfreeze23.vbparity.vbabiesa.model;

import com.coolfreeze23.vbparity.vbabies.NativeBabyModel;
import net.minecraft.client.animation.definitions.SnifferAnimation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.world.entity.animal.sniffer.Sniffer;

/**
 * Native 26.2 SniffletModel (128x128, texture snifflet.png) with the native SnifferModel animation and the static
 * BABY_TRANSFORM (head 1.2x). The sniffer keyframe definitions are unchanged since 1.21.1, so those are used.
 */
public class SniffletModel extends NativeBabyModel<Sniffer> {
    private final ModelPart head;

    public SniffletModel(ModelPart root) {
        super(root);
        this.head = root.getChild("bone").getChild("body").getChild("head");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition bone = root.addOrReplaceChild("bone", CubeListBuilder.create(), PartPose.offset(0.0F, 24.0F, 0.0F));
        PartDefinition body = bone.addOrReplaceChild(
            "body",
            CubeListBuilder.create()
                .texOffs(0, 35)
                .addBox(-13.0F, -14.0F, -0.5F, 14.0F, 14.0F, 20.0F, new CubeDeformation(0.25F))
                .texOffs(0, 0)
                .addBox(-13.0F, -14.0F, -0.5F, 14.0F, 15.0F, 20.0F)
                .texOffs(68, 0)
                .addBox(-13.0F, 0.0F, -0.5F, 14.0F, 0.0F, 20.0F),
            PartPose.offset(6.0F, -3.0F, -9.5F)
        );
        PartDefinition head = body.addOrReplaceChild(
            "head",
            CubeListBuilder.create()
                .texOffs(68, 20)
                .addBox(-5.0F, -4.25F, -7.5F, 10.0F, 9.0F, 9.0F)
                .texOffs(88, 20)
                .addBox(-5.0F, 3.75F, -7.5F, 10.0F, 0.0F, 9.0F),
            PartPose.offset(-6.0F, -4.75F, 0.0F)
        );
        head.addOrReplaceChild(
            "left_ear", CubeListBuilder.create().texOffs(104, 38).addBox(0.0F, 0.0F, -2.0F, 1.0F, 11.0F, 3.0F), PartPose.offset(5.0F, -4.25F, -1.5F)
        );
        head.addOrReplaceChild(
            "right_ear", CubeListBuilder.create().texOffs(96, 38).addBox(-1.0F, 0.0F, -2.0F, 1.0F, 11.0F, 3.0F), PartPose.offset(-5.0F, -4.25F, -1.5F)
        );
        head.addOrReplaceChild(
            "nose", CubeListBuilder.create().texOffs(68, 47).addBox(-5.0F, -3.0F, -2.0F, 10.0F, 3.0F, 4.0F), PartPose.offset(0.0F, -1.25F, -9.5F)
        );
        head.addOrReplaceChild(
            "lower_beak", CubeListBuilder.create().texOffs(68, 38).addBox(-5.0F, -2.5F, -2.0F, 10.0F, 5.0F, 4.0F), PartPose.offset(0.0F, 1.25F, -9.5F)
        );
        bone.addOrReplaceChild(
            "right_front_leg", CubeListBuilder.create().texOffs(0, 69).addBox(-2.0F, -1.0F, -2.0F, 4.0F, 5.0F, 4.0F), PartPose.offset(-4.0F, -4.0F, -7.0F)
        );
        bone.addOrReplaceChild(
            "right_mid_leg", CubeListBuilder.create().texOffs(0, 78).addBox(-2.0F, -1.0F, -2.0F, 4.0F, 5.0F, 4.0F), PartPose.offset(-4.0F, -4.0F, 0.0F)
        );
        bone.addOrReplaceChild(
            "right_hind_leg", CubeListBuilder.create().texOffs(0, 87).addBox(-2.0F, -1.0F, -2.0F, 4.0F, 5.0F, 4.0F), PartPose.offset(-4.0F, -4.0F, 7.0F)
        );
        bone.addOrReplaceChild(
            "left_front_leg", CubeListBuilder.create().texOffs(16, 69).addBox(-2.0F, -1.0F, -2.0F, 4.0F, 5.0F, 4.0F), PartPose.offset(4.0F, -4.0F, -7.0F)
        );
        bone.addOrReplaceChild(
            "left_mid_leg", CubeListBuilder.create().texOffs(16, 78).addBox(-2.0F, -1.0F, -2.0F, 4.0F, 5.0F, 4.0F), PartPose.offset(4.0F, -4.0F, 0.0F)
        );
        bone.addOrReplaceChild(
            "left_hind_leg", CubeListBuilder.create().texOffs(16, 87).addBox(-2.0F, -1.0F, -2.0F, 4.0F, 5.0F, 4.0F), PartPose.offset(4.0F, -4.0F, 7.0F)
        );
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public void setupAnim(Sniffer sniffer, float animationPos, float animationSpeed, float ageInTicks, float netHeadYaw, float headPitch) {
        this.reset();
        this.head.xRot = headPitch * (float) (Math.PI / 180.0);
        this.head.yRot = netHeadYaw * (float) (Math.PI / 180.0);
        if (sniffer.isSearching()) {
            this.animateWalk(SnifferAnimation.SNIFFER_SNIFF_SEARCH, animationPos, animationSpeed, 9.0F, 100.0F);
        } else {
            this.animateWalk(SnifferAnimation.SNIFFER_WALK, animationPos, animationSpeed, 9.0F, 100.0F);
        }
        this.animate(sniffer.diggingAnimationState, SnifferAnimation.SNIFFER_DIG, ageInTicks);
        this.animate(sniffer.sniffingAnimationState, SnifferAnimation.SNIFFER_LONGSNIFF, ageInTicks);
        this.animate(sniffer.risingAnimationState, SnifferAnimation.SNIFFER_STAND_UP, ageInTicks);
        this.animate(sniffer.feelingHappyAnimationState, SnifferAnimation.SNIFFER_HAPPY, ageInTicks);
        this.animate(sniffer.scentingAnimationState, SnifferAnimation.SNIFFER_SNIFFSNIFF, ageInTicks);
        this.applyStatic(SnifferAnimation.BABY_TRANSFORM);
    }
}
