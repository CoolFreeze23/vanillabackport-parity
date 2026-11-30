package com.coolfreeze23.vbparity.vbabiesa.model;

import com.coolfreeze23.vbparity.rng.NativeMth;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.ChestedHorseModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.animal.horse.AbstractChestedHorse;

/**
 * Native 26.2 BabyDonkeyModel (64x64, used for donkey and mule foals: layers donkey_baby / mule_baby) with the native
 * AbstractEquineModel / DonkeyModel / BabyDonkeyModel animation (head pitch fixed at -30 degrees, leg standing offsets
 * 1 / 0.5, stand angle 60 degrees, tail x offset -45 degrees, the native hind-leg lerp that reads the left leg twice).
 * Native AbstractHorseRenderer values (eat/stand/mouth animation, tail counter, water) come from the entity in
 * prepareMobModel. Root-level parts without cubes only satisfy the 1.21.1 ChestedHorseModel constructor (the native
 * mesh keeps legs and head under the body); they render nothing. Drawn whole at full size like native's baby model.
 */
public class BabyDonkeyModel extends ChestedHorseModel<AbstractChestedHorse> {
    private static final float AGE_SCALE = 0.5F;
    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart headPartsNative;
    private final ModelPart rightHindLeg;
    private final ModelPart leftHindLeg;
    private final ModelPart rightFrontLeg;
    private final ModelPart leftFrontLeg;
    private final ModelPart tail;
    private float eating;
    private float standing;
    private float feeding;
    private boolean animateTail;
    private boolean inWater;

    public BabyDonkeyModel(ModelPart root) {
        super(root);
        this.root = root;
        this.body = root.getChild("body");
        this.rightHindLeg = this.body.getChild("right_hind_leg");
        this.leftHindLeg = this.body.getChild("left_hind_leg");
        this.rightFrontLeg = this.body.getChild("right_front_leg");
        this.leftFrontLeg = this.body.getChild("left_front_leg");
        this.headPartsNative = this.body.getChild("head_parts");
        this.tail = this.body.getChild("tail");
    }

    public static LayerDefinition createBabyLayer() {
        MeshDefinition meshdefinition = new MeshDefinition();
        PartDefinition partdefinition = meshdefinition.getRoot();
        PartDefinition body = partdefinition.addOrReplaceChild(
            "body",
            CubeListBuilder.create().texOffs(0, 13).addBox(-5.0F, -3.0F, -7.0F, 8.0F, 6.0F, 14.0F, new CubeDeformation(0.0F)),
            PartPose.offset(1.0F, 14.0F, 0.0F)
        );
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create(), PartPose.offset(0.0F, -1.5F, 6.5F));
        tail.addOrReplaceChild(
            "tail_r1",
            CubeListBuilder.create().texOffs(24, 33).addBox(-2.5F, -1.0F, -0.5F, 3.0F, 3.0F, 8.0F, new CubeDeformation(0.0F)),
            PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -0.7418F, 0.0F, 0.0F)
        );
        body.addOrReplaceChild(
            "left_hind_leg",
            CubeListBuilder.create().texOffs(12, 44).addBox(-2.5F, -1.5F, -1.5F, 3.0F, 8.0F, 3.0F, new CubeDeformation(0.0F)),
            PartPose.offset(2.25F, 3.5F, 5.25F)
        );
        body.addOrReplaceChild(
            "right_hind_leg",
            CubeListBuilder.create().texOffs(0, 44).addBox(-2.5F, -1.5F, -1.5F, 3.0F, 8.0F, 3.0F, new CubeDeformation(0.0F)),
            PartPose.offset(-2.4F, 3.5F, 5.4F)
        );
        body.addOrReplaceChild(
            "left_front_leg",
            CubeListBuilder.create().texOffs(12, 33).addBox(-2.5F, -1.5F, -1.5F, 3.0F, 8.0F, 3.0F, new CubeDeformation(0.0F)),
            PartPose.offset(2.4F, 3.5F, -5.3F)
        );
        body.addOrReplaceChild(
            "right_front_leg",
            CubeListBuilder.create().texOffs(0, 33).addBox(-2.5F, -1.5F, -1.5F, 3.0F, 8.0F, 3.0F, new CubeDeformation(0.0F)),
            PartPose.offset(-2.4F, 3.5F, -5.4F)
        );
        PartDefinition neck = body.addOrReplaceChild("head_parts", CubeListBuilder.create(), PartPose.offset(0.0F, -3.0F, -5.0F));
        neck.addOrReplaceChild(
            "neck_r1",
            CubeListBuilder.create().texOffs(30, 9).addBox(-3.0F, -6.0F, -3.0F, 4.0F, 8.0F, 4.0F, new CubeDeformation(0.0F)),
            PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.3927F, 0.0F, 0.0F)
        );
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create(), PartPose.offset(0.0F, -5.0F, -3.0F));
        head.addOrReplaceChild(
            "head_r1",
            CubeListBuilder.create().texOffs(0, 0).addBox(-4.0F, -3.6F, -8.4F, 6.0F, 4.0F, 9.0F, new CubeDeformation(0.0F)),
            PartPose.offsetAndRotation(0.0F, -1.0F, 1.0F, 0.3927F, 0.0F, 0.0F)
        );
        head.addOrReplaceChild(
            "left_ear",
            CubeListBuilder.create().texOffs(0, 0).addBox(-2.0F, -6.5F, -0.3F, 2.0F, 7.0F, 1.0F, new CubeDeformation(0.0F)),
            PartPose.offsetAndRotation(2.0F, -3.5F, -1.0F, 0.48F, 0.0F, 0.48F)
        );
        head.addOrReplaceChild(
            "right_ear",
            CubeListBuilder.create().texOffs(22, 0).mirror().addBox(-2.0F, -6.5F, -0.3F, 2.0F, 7.0F, 1.0F, new CubeDeformation(0.0F)).mirror(false),
            PartPose.offsetAndRotation(-2.0F, -3.5F, -1.0F, 0.48F, 0.0F, -0.48F)
        );
        body.addOrReplaceChild("right_chest", CubeListBuilder.create(), PartPose.offset(-1.0F, 10.0F, 0.0F));
        body.addOrReplaceChild("left_chest", CubeListBuilder.create(), PartPose.offset(-1.0F, 10.0F, 0.0F));
        // Empty parts the 1.21.1 HorseModel constructor looks up.
        body.addOrReplaceChild("saddle", CubeListBuilder.create(), PartPose.ZERO);
        PartDefinition dummyHead = partdefinition.addOrReplaceChild("head_parts", CubeListBuilder.create(), PartPose.ZERO);
        for (String part : new String[] {"left_saddle_mouth", "right_saddle_mouth", "left_saddle_line", "right_saddle_line", "head_saddle", "mouth_saddle_wrap"}) {
            dummyHead.addOrReplaceChild(part, CubeListBuilder.create(), PartPose.ZERO);
        }
        for (String leg : new String[] {"right_hind_leg", "left_hind_leg", "right_front_leg", "left_front_leg",
            "right_hind_baby_leg", "left_hind_baby_leg", "right_front_baby_leg", "left_front_baby_leg"}) {
            partdefinition.addOrReplaceChild(leg, CubeListBuilder.create(), PartPose.ZERO);
        }
        return LayerDefinition.create(meshdefinition, 64, 64);
    }

    @Override
    public void prepareMobModel(AbstractChestedHorse entity, float limbSwing, float limbSwingAmount, float partialTick) {
        // Native AbstractHorseRenderer.extractRenderState.
        this.eating = entity.getEatAnim(partialTick);
        this.standing = entity.getStandAnim(partialTick);
        this.feeding = entity.getMouthAnim(partialTick);
        this.animateTail = entity.tailCounter > 0;
        this.inWater = entity.isInWater();
    }

    @Override
    public void setupAnim(AbstractChestedHorse entity, float animationPos, float animationSpeed, float ageInTicks, float netHeadYaw, float headPitch) {
        this.root.getAllParts().forEach(ModelPart::resetPose);
        // AbstractEquineModel.setupAnim
        float clampedYRot = Mth.clamp(netHeadYaw, -20.0F, 20.0F);
        float headRotXRad = headPitch * (float) (Math.PI / 180.0);
        if (animationSpeed > 0.2F) {
            headRotXRad += NativeMth.cos(animationPos * 0.8F) * 0.15F * animationSpeed;
        }
        float eating = this.eating;
        float standing = this.standing;
        float iStanding = 1.0F - standing;
        float feedingAnim = this.feeding;
        ModelPart headParts = this.headPartsNative;
        headParts.xRot = (float) (Math.PI / 6) + headRotXRad;
        headParts.yRot = clampedYRot * (float) (Math.PI / 180.0);
        float waterMultiplier = this.inWater ? 0.2F : 1.0F;
        float legAnim1 = NativeMth.cos(waterMultiplier * animationPos * 0.6662F + (float) Math.PI);
        float legXRotAnim = legAnim1 * 0.8F * animationSpeed;
        float baseHeadAngle = (1.0F - Math.max(standing, eating)) * ((float) (Math.PI / 6) + headRotXRad + feedingAnim * NativeMth.sin(ageInTicks) * 0.05F);
        headParts.xRot = standing * ((float) (Math.PI / 12) + headRotXRad) + eating * (2.1816616F + NativeMth.sin(ageInTicks) * 0.05F) + baseHeadAngle;
        headParts.yRot = standing * clampedYRot * (float) (Math.PI / 180.0) + (1.0F - Math.max(standing, eating)) * headParts.yRot;
        // BabyDonkeyModel.animateHeadPartsPlacement
        headParts.y = Mth.lerp(eating, headParts.y, -1.2F);
        headParts.z = Mth.lerp(standing, headParts.z, -3.6F);
        this.body.xRot = standing * (float) (-Math.PI / 4) + iStanding * this.body.xRot;
        this.leftFrontLeg.y = this.leftFrontLeg.y - 1.0F * standing;
        this.leftFrontLeg.z = this.leftFrontLeg.z + 0.5F * standing;
        this.rightFrontLeg.y = this.leftFrontLeg.y;
        this.rightFrontLeg.z = this.leftFrontLeg.z;
        float standAngle = (float) (Math.PI / 3) * standing;
        float bobValue = NativeMth.cos(ageInTicks * 0.6F + (float) Math.PI);
        float legStandingXRotOffset = 0.0F;
        float rlegRot = (legStandingXRotOffset + bobValue) * standing + legXRotAnim * iStanding;
        float llegRot = (legStandingXRotOffset - bobValue) * standing - legXRotAnim * iStanding;
        this.leftHindLeg.xRot = standAngle - legAnim1 * 0.5F * animationSpeed * iStanding;
        this.rightHindLeg.xRot = standAngle + legAnim1 * 0.5F * animationSpeed * iStanding;
        this.leftFrontLeg.xRot = rlegRot;
        this.rightFrontLeg.xRot = llegRot;
        // BabyDonkeyModel.offsetLegPositionWhenStanding (native reads the left leg for both)
        this.leftHindLeg.y = Mth.lerp(standing, this.leftHindLeg.y, -0.3F);
        this.rightHindLeg.y = Mth.lerp(standing, this.leftHindLeg.y, -0.3F);
        this.tail.xRot = (float) (-Math.PI / 4) + (float) (Math.PI / 6) + animationSpeed * 0.75F;
        this.tail.y += animationSpeed * AGE_SCALE;
        this.tail.z += animationSpeed * 2.0F * AGE_SCALE;
        this.tail.yRot = this.animateTail ? NativeMth.cos(ageInTicks * 0.7F) : 0.0F;
        // DonkeyModel.setupAnim: the baby chests have no cubes. BabyDonkeyModel.setupAnim: head pitch fixed at -30.
        float fixedHeadRotXRad = -30.0F * (float) (Math.PI / 180.0);
        float fixedBaseHeadAngle = (1.0F - Math.max(standing, eating)) * ((float) (Math.PI / 6) + fixedHeadRotXRad + feedingAnim * NativeMth.sin(ageInTicks) * 0.05F);
        headParts.xRot = standing * ((float) (Math.PI / 12) + fixedHeadRotXRad)
            + eating * ((float) (Math.PI / 2) + NativeMth.sin(ageInTicks) * 0.05F)
            + fixedBaseHeadAngle;
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, int color) {
        this.root.render(poseStack, buffer, packedLight, packedOverlay, color);
    }
}
