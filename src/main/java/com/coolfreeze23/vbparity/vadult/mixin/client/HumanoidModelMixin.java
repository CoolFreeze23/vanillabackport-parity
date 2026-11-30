package com.coolfreeze23.vbparity.vadult.mixin.client;

import com.coolfreeze23.vbparity.vadult.AdultModels;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Native HumanoidModel.setupAnim:
 * <ul>
 * <li>arm posing: the arm of the hand that is not in use (or posed second) is posed too unless the first pose holds
 * both arms (bow, trident/spear throw, crossbow charge/hold); 1.21.1 never poses the free arm while an item is in use
 * (so an offhand torch or shield hangs unposed while eating) and always poses the second arm otherwise (so a mainhand
 * item breaks an offhand crossbow hold);</li>
 * <li>sneaking keeps the legs at y 12.0 (1.21.1 drops them to 12.2).</li>
 * </ul>
 */
@Mixin(HumanoidModel.class)
public abstract class HumanoidModelMixin<T extends LivingEntity> {
    @Shadow @Final public ModelPart rightArm;
    @Shadow @Final public ModelPart leftArm;
    @Shadow public HumanoidModel.ArmPose leftArmPose;
    @Shadow public HumanoidModel.ArmPose rightArmPose;

    @Shadow
    private void poseRightArm(T livingEntity) {
        throw new AssertionError();
    }

    @Shadow
    private void poseLeftArm(T livingEntity) {
        throw new AssertionError();
    }

    @Unique
    private final float[] vbp$armsBeforePose = new float[12];

    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getMainArm()Lnet/minecraft/world/entity/HumanoidArm;", ordinal = 0))
    private void vbp$saveArms(T entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, CallbackInfo ci) {
        float[] s = this.vbp$armsBeforePose;
        ModelPart[] arms = {this.rightArm, this.leftArm};
        for (int i = 0; i < 2; i++) {
            s[i * 6] = arms[i].x;
            s[i * 6 + 1] = arms[i].y;
            s[i * 6 + 2] = arms[i].z;
            s[i * 6 + 3] = arms[i].xRot;
            s[i * 6 + 4] = arms[i].yRot;
            s[i * 6 + 5] = arms[i].zRot;
        }
    }

    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/model/HumanoidModel;setupAttackAnimation(Lnet/minecraft/world/entity/LivingEntity;F)V"))
    private void vbp$nativeArmPosing(T entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, CallbackInfo ci) {
        if (!AdultModels.on()) {
            return;
        }
        float[] s = this.vbp$armsBeforePose;
        ModelPart[] arms = {this.rightArm, this.leftArm};
        for (int i = 0; i < 2; i++) {
            arms[i].setPos(s[i * 6], s[i * 6 + 1], s[i * 6 + 2]);
            arms[i].setRotation(s[i * 6 + 3], s[i * 6 + 4], s[i * 6 + 5]);
        }
        boolean rightHanded = entity.getMainArm() == HumanoidArm.RIGHT;
        boolean rightFirst;
        if (entity.isUsingItem()) {
            rightFirst = (entity.getUsedItemHand() == InteractionHand.MAIN_HAND) == rightHanded;
        } else {
            boolean twoHandedOffhand = rightHanded ? this.leftArmPose.isTwoHanded() : this.rightArmPose.isTwoHanded();
            rightFirst = rightHanded == twoHandedOffhand;
        }
        if (rightFirst) {
            this.poseRightArm(entity);
            if (!vbp$affectsOffhand(this.rightArmPose)) {
                this.poseLeftArm(entity);
            }
        } else {
            this.poseLeftArm(entity);
            if (!vbp$affectsOffhand(this.leftArmPose)) {
                this.poseRightArm(entity);
            }
        }
    }

    /** Native ArmPose.affectsOffhandPose (custom NeoForge poses: when two-handed). */
    @Unique
    private static boolean vbp$affectsOffhand(HumanoidModel.ArmPose pose) {
        return switch (pose.name()) {
            case "BOW_AND_ARROW", "THROW_SPEAR", "CROSSBOW_CHARGE", "CROSSBOW_HOLD" -> true;
            case "EMPTY", "ITEM", "BLOCK", "SPYGLASS", "TOOT_HORN", "BRUSH" -> false;
            default -> pose.isTwoHanded();
        };
    }

    @ModifyConstant(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", constant = @Constant(floatValue = 12.2F))
    private float vbp$sneakLegs(float value) {
        return AdultModels.on() ? 12.0F : value;
    }
}
