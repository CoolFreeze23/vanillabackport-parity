package com.coolfreeze23.vbparity.vbabiesa.model;

import com.coolfreeze23.vbparity.rng.NativeMth;
import com.coolfreeze23.vbparity.vbabiesa.NativeKeyframes;
import com.coolfreeze23.vbparity.vbabiesa.anim.NativeFoxBabyAnimation;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.FoxModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.world.entity.animal.Fox;

/**
 * Native 26.2 BabyFoxModel (32x32) with the native FoxModel pose logic and the FoxBabyAnimation walk. The render-state
 * values native reads (head roll, crouch amount, poses) come from the fox in prepareMobModel. Drawn whole at full size
 * like the native AgeableMobRenderer baby model; each frame starts from the rest pose.
 */
public class BabyFoxModel extends FoxModel<Fox> {
    private static final float AGE_SCALE = 0.5F;
    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart body;
    private final ModelPart rightHindLeg;
    private final ModelPart leftHindLeg;
    private final ModelPart rightFrontLeg;
    private final ModelPart leftFrontLeg;
    private final ModelPart tail;
    private final NativeKeyframes babyWalkAnimation;
    private float legMotionPos;
    private float headRollAngle;
    private float crouchAmount;
    private boolean crouching;
    private boolean sleeping;
    private boolean sitting;
    private boolean faceplanted;

    public BabyFoxModel(ModelPart root) {
        super(root);
        this.root = root;
        this.head = root.getChild("head");
        this.body = root.getChild("body");
        this.rightHindLeg = root.getChild("right_hind_leg");
        this.leftHindLeg = root.getChild("left_hind_leg");
        this.rightFrontLeg = root.getChild("right_front_leg");
        this.leftFrontLeg = root.getChild("left_front_leg");
        this.tail = this.body.getChild("tail");
        this.babyWalkAnimation = new NativeKeyframes(root, NativeFoxBabyAnimation.FOX_BABY_WALK);
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition meshdefinition = new MeshDefinition();
        PartDefinition root = meshdefinition.getRoot();
        root.addOrReplaceChild(
            "head",
            CubeListBuilder.create()
                .texOffs(0, 0)
                .addBox(-3.0F, -2.125F, -5.125F, 6.0F, 5.0F, 5.0F, new CubeDeformation(0.0F))
                .texOffs(18, 20)
                .addBox(-1.0F, 0.875F, -7.125F, 2.0F, 2.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(22, 8)
                .addBox(-3.0F, -4.125F, -4.125F, 2.0F, 2.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(22, 11)
                .addBox(1.0F, -4.125F, -4.125F, 2.0F, 2.0F, 1.0F, new CubeDeformation(0.0F)),
            PartPose.offset(0.0F, 18.125F, 0.125F)
        );
        root.addOrReplaceChild(
            "right_hind_leg",
            CubeListBuilder.create().texOffs(22, 4).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 2.0F, 2.0F, new CubeDeformation(0.0F)),
            PartPose.offset(-1.5F, 22.0F, 4.0F)
        );
        root.addOrReplaceChild(
            "left_hind_leg",
            CubeListBuilder.create().texOffs(22, 0).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 2.0F, 2.0F, new CubeDeformation(0.0F)),
            PartPose.offset(1.5F, 22.0F, 4.0F)
        );
        root.addOrReplaceChild(
            "right_front_leg",
            CubeListBuilder.create().texOffs(22, 4).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 2.0F, 2.0F, new CubeDeformation(0.0F)),
            PartPose.offset(-1.5F, 22.0F, 0.0F)
        );
        root.addOrReplaceChild(
            "left_front_leg",
            CubeListBuilder.create().texOffs(22, 0).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 2.0F, 2.0F, new CubeDeformation(0.0F)),
            PartPose.offset(1.5F, 22.0F, 0.0F)
        );
        PartDefinition body = root.addOrReplaceChild(
            "body",
            CubeListBuilder.create().texOffs(0, 10).addBox(-2.5F, -2.0F, -3.0F, 5.0F, 4.0F, 6.0F, new CubeDeformation(0.0F)),
            PartPose.offset(0.0F, 20.0F, 2.0F)
        );
        body.addOrReplaceChild(
            "tail",
            CubeListBuilder.create().texOffs(0, 20).addBox(-1.5F, -1.48F, -1.0F, 3.0F, 3.0F, 6.0F, new CubeDeformation(0.0F)),
            PartPose.offset(0.0F, -0.5F, 3.0F)
        );
        return LayerDefinition.create(meshdefinition, 32, 32);
    }

    @Override
    public void prepareMobModel(Fox fox, float limbSwing, float limbSwingAmount, float partialTick) {
        // Native FoxRenderer.extractRenderState.
        this.headRollAngle = fox.getHeadRollAngle(partialTick);
        this.crouching = fox.isCrouching();
        this.crouchAmount = fox.getCrouchAmount(partialTick);
        this.sleeping = fox.isSleeping();
        this.sitting = fox.isSitting();
        this.faceplanted = fox.isFaceplanted();
    }

    @Override
    public void setupAnim(Fox fox, float animationPos, float animationSpeed, float ageInTicks, float netHeadYaw, float headPitch) {
        this.root.getAllParts().forEach(ModelPart::resetPose);
        // FoxModel.setupAnim with the BabyFoxModel overrides.
        this.setWalkingPose(animationPos, animationSpeed);
        if (this.crouching) {
            this.setCrouchingPose(ageInTicks);
        } else if (this.sleeping) {
            this.setSleepingPose();
        } else if (this.sitting) {
            this.setSittingPose();
        }
        // FoxModel.setPouncingPose is empty and BabyFoxModel does not override it.
        if (!this.sleeping && !this.faceplanted && !this.crouching) {
            this.head.xRot = headPitch * (float) (Math.PI / 180.0);
            this.head.yRot = netHeadYaw * (float) (Math.PI / 180.0);
        }
        if (this.sleeping) {
            this.head.xRot = 0.0F;
            this.head.yRot = (float) (-Math.PI * 2.0 / 3.0);
            this.head.zRot = NativeMth.cos(ageInTicks * 0.027F) / 22.0F;
        }
        if (this.faceplanted) {
            this.legMotionPos += 0.67F;
            this.rightHindLeg.xRot = NativeMth.cos(this.legMotionPos * 0.4662F) * 0.1F;
            this.leftHindLeg.xRot = NativeMth.cos(this.legMotionPos * 0.4662F + (float) Math.PI) * 0.1F;
            this.rightFrontLeg.xRot = NativeMth.cos(this.legMotionPos * 0.4662F + (float) Math.PI) * 0.1F;
            this.leftFrontLeg.xRot = NativeMth.cos(this.legMotionPos * 0.4662F) * 0.1F;
        }
    }

    private void setSittingPose() {
        this.head.xRot = 0.0F;
        this.head.yRot = 0.0F;
        this.body.xRot = -0.959931F;
        this.body.z = this.body.z - 4.5F * AGE_SCALE;
        this.body.y = this.body.y + 3.0F * AGE_SCALE;
        this.tail.y -= 0.6F;
        this.tail.z = this.tail.z - 2.0F * AGE_SCALE;
        this.tail.xRot = 0.95993114F;
        this.head.y -= 0.75F;
        this.head.z += 0.0F;
        this.rightFrontLeg.xRot = (float) (-Math.PI / 12);
        this.leftFrontLeg.xRot = (float) (-Math.PI / 12);
        this.rightFrontLeg.z -= 1.5F;
        this.leftFrontLeg.z -= 1.5F;
        this.rightFrontLeg.x += 0.01F;
        this.leftFrontLeg.x -= 0.01F;
        this.rightHindLeg.z -= 3.75F;
        this.leftHindLeg.z -= 3.75F;
        this.rightHindLeg.x += 0.01F;
        this.leftHindLeg.x -= 0.01F;
    }

    private void setSleepingPose() {
        this.rightHindLeg.visible = false;
        this.leftHindLeg.visible = false;
        this.rightFrontLeg.visible = false;
        this.leftFrontLeg.visible = false;
        this.body.zRot = (float) (-Math.PI / 2);
        this.body.xRot = (float) (-Math.PI / 18);
        this.body.y += 1.5F;
        this.body.z -= 1.5F;
        this.body.x -= 1.5F;
        this.tail.xRot = (float) (-Math.PI * 5.0 / 6.0);
        this.tail.xRot = -2.1816616F;
        this.tail.x -= 0.7F;
        this.tail.z += 0.6F;
        this.tail.y += 0.9F;
        this.head.x -= 2.0F;
        this.head.y += 2.8F;
        this.head.z -= 4.0F;
        this.head.yRot = (float) (-Math.PI * 2.0 / 3.0);
        this.head.zRot = 0.0F;
    }

    private void setWalkingPose(float animationPos, float animationSpeed) {
        this.head.zRot = this.headRollAngle;
        this.rightHindLeg.visible = true;
        this.leftHindLeg.visible = true;
        this.rightFrontLeg.visible = true;
        this.leftFrontLeg.visible = true;
        this.babyWalkAnimation.applyWalk(animationPos, animationSpeed, 1.0F, 2.5F);
    }

    private void setCrouchingPose(float ageInTicks) {
        this.body.xRot += 0.10471976F;
        this.head.y = this.head.y + this.crouchAmount * AGE_SCALE;
        float wiggleAmount = NativeMth.cos(ageInTicks) * 0.05F;
        this.body.yRot = wiggleAmount;
        this.rightHindLeg.zRot = wiggleAmount;
        this.leftHindLeg.zRot = wiggleAmount;
        this.rightFrontLeg.zRot = wiggleAmount / 2.0F;
        this.leftFrontLeg.zRot = wiggleAmount / 2.0F;
        this.body.y = this.body.y + this.crouchAmount / 6.0F;
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, int color) {
        this.root.render(poseStack, buffer, packedLight, packedOverlay, color);
    }
}
