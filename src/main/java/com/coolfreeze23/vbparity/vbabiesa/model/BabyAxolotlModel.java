package com.coolfreeze23.vbparity.vbabiesa.model;

import com.coolfreeze23.vbparity.vbabies.NativeBabyModel;
import com.coolfreeze23.vbparity.vbabiesa.BabyAxolotlStates;
import com.coolfreeze23.vbparity.vbabiesa.anim.NativeBabyAxolotlAnimation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.world.entity.animal.axolotl.Axolotl;

/**
 * Native 26.2 BabyAxolotlModel (32x32) with its keyframe animations, driven by the native baby animation states that
 * {@code AxolotlBabyAnimationMixin} keeps on the client entity. Like native, the walk-underwater animation is applied
 * with the walk state (so the walk-underwater state itself never shows).
 */
public class BabyAxolotlModel extends NativeBabyModel<Axolotl> {
    public BabyAxolotlModel(ModelPart root) {
        super(root);
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition meshdefinition = new MeshDefinition();
        PartDefinition partdefinition = meshdefinition.getRoot();
        PartDefinition root = partdefinition.addOrReplaceChild("root", CubeListBuilder.create(), PartPose.offset(0.0F, 24.0F, 0.0F));
        PartDefinition body = root.addOrReplaceChild(
            "body",
            CubeListBuilder.create()
                .texOffs(0, 0)
                .addBox(-2.0F, -0.75F, -2.75F, 4.0F, 2.0F, 6.0F, new CubeDeformation(0.0F))
                .texOffs(0, 12)
                .addBox(0.0F, -1.75F, -2.75F, 0.0F, 3.0F, 5.0F, new CubeDeformation(0.0F)),
            PartPose.offset(0.0F, -1.25F, 1.75F)
        );
        body.addOrReplaceChild(
            "right_front_leg",
            CubeListBuilder.create().texOffs(20, 16).addBox(-3.0F, 0.0F, -0.5F, 3.0F, 0.0F, 1.0F, new CubeDeformation(0.0F)),
            PartPose.offset(-2.0F, 0.25F, -1.25F)
        );
        PartDefinition rightLeg = body.addOrReplaceChild(
            "right_hind_leg", CubeListBuilder.create(), PartPose.offsetAndRotation(-2.0F, 0.25F, 1.75F, 0.0F, 1.5708F, 1.5708F)
        );
        rightLeg.addOrReplaceChild(
            "right_leg_r1",
            CubeListBuilder.create().texOffs(20, 14).addBox(0.0F, 0.0F, -0.5F, 3.0F, 0.0F, 1.0F, new CubeDeformation(0.0F)),
            PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -1.5708F, 0.0F, 1.5708F)
        );
        body.addOrReplaceChild(
            "left_front_leg",
            CubeListBuilder.create().texOffs(20, 13).addBox(0.0F, 0.0F, -0.5F, 3.0F, 0.0F, 1.0F, new CubeDeformation(0.0F)),
            PartPose.offset(2.0F, 0.25F, -1.25F)
        );
        body.addOrReplaceChild(
            "left_hind_leg",
            CubeListBuilder.create().texOffs(20, 14).addBox(0.0F, 0.0F, -0.5F, 3.0F, 0.0F, 1.0F, new CubeDeformation(0.0F)),
            PartPose.offset(2.0F, 0.25F, 1.75F)
        );
        body.addOrReplaceChild(
            "tail",
            CubeListBuilder.create().texOffs(10, 9).addBox(0.0F, -1.5F, -1.0F, 0.0F, 3.0F, 8.0F, new CubeDeformation(0.0F)),
            PartPose.offset(0.0F, -0.25F, 3.25F)
        );
        PartDefinition head = body.addOrReplaceChild(
            "head",
            CubeListBuilder.create().texOffs(0, 8).addBox(-3.0F, -2.0F, -4.0F, 6.0F, 3.0F, 4.0F, new CubeDeformation(0.0F)),
            PartPose.offset(0.0F, 0.25F, -2.75F)
        );
        head.addOrReplaceChild(
            "left_gills",
            CubeListBuilder.create().texOffs(20, 8).addBox(0.0F, -3.5F, 0.0F, 3.0F, 5.0F, 0.0F, new CubeDeformation(0.0F)),
            PartPose.offset(3.0F, -0.5F, -2.0F)
        );
        head.addOrReplaceChild(
            "right_gills",
            CubeListBuilder.create().texOffs(20, 3).addBox(-3.0F, -3.5F, 0.0F, 3.0F, 5.0F, 0.0F, new CubeDeformation(0.0F)),
            PartPose.offset(-3.0F, -0.5F, -2.0F)
        );
        head.addOrReplaceChild(
            "top_gills",
            CubeListBuilder.create().texOffs(20, 0).addBox(-3.0F, -3.0F, 0.0F, 6.0F, 3.0F, 0.0F, new CubeDeformation(0.0F)),
            PartPose.offset(0.0F, -2.0F, -2.0F)
        );
        return LayerDefinition.create(meshdefinition, 32, 32);
    }

    @Override
    public void setupAnim(Axolotl axolotl, float animationPos, float animationSpeed, float ageInTicks, float netHeadYaw, float headPitch) {
        this.reset();
        BabyAxolotlStates states = (BabyAxolotlStates) axolotl;
        if (states.vbp$walk().isStarted()) {
            this.animateWalk(NativeBabyAxolotlAnimation.AXOLOTL_WALK_FLOOR, animationPos, animationSpeed, 15.0F, 30.0F);
        }
        this.animate(states.vbp$swim(), NativeBabyAxolotlAnimation.BABY_AXOLOTL_SWIM, ageInTicks);
        this.animate(states.vbp$walk(), NativeBabyAxolotlAnimation.WALK_FLOOR_UNDERWATER, ageInTicks);
        this.animate(states.vbp$idleOnGround(), NativeBabyAxolotlAnimation.BABY_AXOLOTL_IDLE_FLOOR, ageInTicks);
        this.animate(states.vbp$idleUnderWater(), NativeBabyAxolotlAnimation.IDLE_UNDERWATER, ageInTicks);
        this.animate(states.vbp$idleUnderWaterOnGround(), NativeBabyAxolotlAnimation.IDLE_FLOOR_UNDERWATER, ageInTicks);
        this.animate(states.vbp$playDead(), NativeBabyAxolotlAnimation.BABY_AXOLOTL_PLAY_DEAD, ageInTicks);
    }
}
