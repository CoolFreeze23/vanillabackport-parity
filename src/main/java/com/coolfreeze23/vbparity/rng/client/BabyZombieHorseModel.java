package com.coolfreeze23.vbparity.rng.client;

import com.coolfreeze23.vbparity.rng.NativeMth;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.HorseModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.animal.horse.AbstractHorse;

/**
 * Zombie horse foal (p2-mayhem residue): port of native 26.2 {@code BabyHorseModel} (64x64, layer zombie_horse_baby,
 * texture horse_zombie_baby.png) and the {@code AbstractEquineModel.setupAnim} it inherits, with the baby overrides
 * (leg standing offsets 4 / 0, tail x offset -90 degrees, head placement lerps 0 / -2 / 2) and ageScale 0.5. It renders
 * the whole mesh at full size, like native's AgeableMobRenderer baby model (1.21.1's AgeableListModel would scale it
 * down). The empty baby-leg and saddle parts only satisfy the 1.21.1 {@code HorseModel} constructor; foals are never
 * saddled. Each frame starts from the rest pose, like native {@code Model.setupAnim}.
 */
public class BabyZombieHorseModel extends HorseModel<AbstractHorse> {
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

    public BabyZombieHorseModel(ModelPart root) {
        super(root);
        this.root = root;
        this.body = root.getChild("body");
        this.headPartsNative = root.getChild("head_parts");
        this.rightHindLeg = root.getChild("right_hind_leg");
        this.leftHindLeg = root.getChild("left_hind_leg");
        this.rightFrontLeg = root.getChild("right_front_leg");
        this.leftFrontLeg = root.getChild("left_front_leg");
        this.tail = this.body.getChild("tail");
    }

    public static LayerDefinition createBodyLayer() {
        CubeDeformation g = CubeDeformation.NONE;
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild(
            "body", CubeListBuilder.create().texOffs(0, 13).addBox(-4.0F, -3.5F, -7.0F, 8.0F, 7.0F, 14.0F, g), PartPose.offset(0.0F, 12.5F, 0.0F)
        );
        body.addOrReplaceChild(
            "tail",
            CubeListBuilder.create().texOffs(24, 34).addBox(-1.5F, -1.5F, -1.0F, 3.0F, 3.0F, 8.0F, g),
            PartPose.offsetAndRotation(0.0F, -1.0F, 7.0F, -0.7418F, 0.0F, 0.0F)
        );
        root.addOrReplaceChild(
            "left_hind_leg", CubeListBuilder.create().texOffs(12, 46).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 9.0F, 3.0F, g), PartPose.offset(2.4F, 16.0F, 5.4F)
        );
        root.addOrReplaceChild(
            "right_hind_leg", CubeListBuilder.create().texOffs(0, 46).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 9.0F, 3.0F, g), PartPose.offset(-2.4F, 16.0F, 5.4F)
        );
        root.addOrReplaceChild(
            "left_front_leg", CubeListBuilder.create().texOffs(12, 34).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 9.0F, 3.0F, g), PartPose.offset(2.4F, 16.0F, -5.4F)
        );
        root.addOrReplaceChild(
            "right_front_leg", CubeListBuilder.create().texOffs(0, 34).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 9.0F, 3.0F, g), PartPose.offset(-2.4F, 16.0F, -5.4F)
        );
        PartDefinition neck = root.addOrReplaceChild(
            "head_parts",
            CubeListBuilder.create().texOffs(30, 0).addBox(-2.0F, -6.0F, -2.0F, 4.0F, 8.0F, 4.0F, g),
            PartPose.offsetAndRotation(0.0F, 10.0F, -6.0F, 0.6109F, 0.0F, 0.0F)
        );
        PartDefinition head = neck.addOrReplaceChild(
            "head", CubeListBuilder.create().texOffs(0, 0).addBox(-3.0F, -3.9484F, -6.705F, 6.0F, 4.0F, 9.0F, g), PartPose.offset(0.0F, -6.0516F, -0.2951F)
        );
        head.addOrReplaceChild(
            "left_ear", CubeListBuilder.create().texOffs(0, 4).addBox(-1.0F, -2.5F, -0.8F, 2.0F, 3.0F, 1.0F, g),
            PartPose.offsetAndRotation(2.0F, -4.2484F, 1.9451F, 0.0F, 0.0F, 0.2618F)
        );
        head.addOrReplaceChild(
            "right_ear", CubeListBuilder.create().texOffs(0, 0).addBox(-1.0F, -2.5F, -0.5F, 2.0F, 3.0F, 1.0F, g),
            PartPose.offsetAndRotation(-2.0F, -4.2484F, 1.645F, 0.0F, 0.0F, -0.2618F)
        );
        // Empty parts the 1.21.1 HorseModel constructor looks up.
        for (String leg : new String[] {"right_hind_baby_leg", "left_hind_baby_leg", "right_front_baby_leg", "left_front_baby_leg"}) {
            root.addOrReplaceChild(leg, CubeListBuilder.create(), PartPose.ZERO);
        }
        body.addOrReplaceChild("saddle", CubeListBuilder.create(), PartPose.ZERO);
        for (String part : new String[] {"left_saddle_mouth", "right_saddle_mouth", "left_saddle_line", "right_saddle_line", "head_saddle", "mouth_saddle_wrap"}) {
            neck.addOrReplaceChild(part, CubeListBuilder.create(), PartPose.ZERO);
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void prepareMobModel(AbstractHorse entity, float limbSwing, float limbSwingAmount, float partialTick) {
        // Native AbstractHorseRenderer.extractRenderState.
        this.eating = entity.getEatAnim(partialTick);
        this.standing = entity.getStandAnim(partialTick);
        this.feeding = entity.getMouthAnim(partialTick);
        this.animateTail = entity.tailCounter > 0;
        this.inWater = entity.isInWater();
    }

    @Override
    public void setupAnim(AbstractHorse entity, float animationPos, float animationSpeed, float ageInTicks, float netHeadYaw, float headPitch) {
        this.root.getAllParts().forEach(ModelPart::resetPose);
        float clampedYRot = Mth.clamp(netHeadYaw, -20.0F, 20.0F);
        float headRotXRad = headPitch * (float) (Math.PI / 180.0);
        if (animationSpeed > 0.2F) {
            headRotXRad += NativeMth.cos(animationPos * 0.8F) * 0.15F * animationSpeed;
        }
        float eating = this.eating;
        float standing = this.standing;
        float iStanding = 1.0F - standing;
        ModelPart headParts = this.headPartsNative;
        headParts.xRot = (float) (Math.PI / 6) + headRotXRad;
        headParts.yRot = clampedYRot * (float) (Math.PI / 180.0);
        float waterMultiplier = this.inWater ? 0.2F : 1.0F;
        float legAnim1 = NativeMth.cos(waterMultiplier * animationPos * 0.6662F + (float) Math.PI);
        float legXRotAnim = legAnim1 * 0.8F * animationSpeed;
        float baseHeadAngle = (1.0F - Math.max(standing, eating)) * ((float) (Math.PI / 6) + headRotXRad + this.feeding * NativeMth.sin(ageInTicks) * 0.05F);
        headParts.xRot = standing * ((float) (Math.PI / 12) + headRotXRad) + eating * (2.1816616F + NativeMth.sin(ageInTicks) * 0.05F) + baseHeadAngle;
        headParts.yRot = standing * clampedYRot * (float) (Math.PI / 180.0) + (1.0F - Math.max(standing, eating)) * headParts.yRot;
        // BabyHorseModel.animateHeadPartsPlacement
        headParts.y = headParts.y + Mth.lerp(eating, Mth.lerp(standing, 0.0F, -2.0F), 2.0F);
        headParts.z = Mth.lerp(standing, headParts.z, -4.0F);
        this.body.xRot = standing * (float) (-Math.PI / 4) + iStanding * this.body.xRot;
        this.leftFrontLeg.y = this.leftFrontLeg.y - 4.0F * standing;
        this.leftFrontLeg.z = this.leftFrontLeg.z + 0.0F * standing;
        this.rightFrontLeg.y = this.leftFrontLeg.y;
        this.rightFrontLeg.z = this.leftFrontLeg.z;
        float standAngle = (float) (Math.PI / 12) * standing;
        float bobValue = NativeMth.cos(ageInTicks * 0.6F + (float) Math.PI);
        float legStandingXRotOffset = (float) (-Math.PI / 3);
        float rlegRot = (legStandingXRotOffset + bobValue) * standing + legXRotAnim * iStanding;
        float llegRot = (legStandingXRotOffset - bobValue) * standing - legXRotAnim * iStanding;
        this.leftHindLeg.xRot = standAngle - legAnim1 * 0.5F * animationSpeed * iStanding;
        this.rightHindLeg.xRot = standAngle + legAnim1 * 0.5F * animationSpeed * iStanding;
        this.leftFrontLeg.xRot = rlegRot;
        this.rightFrontLeg.xRot = llegRot;
        this.tail.xRot = (float) (-Math.PI / 2) + (float) (Math.PI / 6) + animationSpeed * 0.75F;
        this.tail.y += animationSpeed * AGE_SCALE;
        this.tail.z += animationSpeed * 2.0F * AGE_SCALE;
        this.tail.yRot = this.animateTail ? NativeMth.cos(ageInTicks * 0.7F) : 0.0F;
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, int color) {
        this.root.render(poseStack, buffer, packedLight, packedOverlay, color);
    }
}
