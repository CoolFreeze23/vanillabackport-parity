package com.coolfreeze23.vbparity.vadult.mixin.client;

import com.coolfreeze23.vbparity.vadult.AdultModels;
import com.coolfreeze23.vbparity.vadult.AxolotlAnimators;
import net.minecraft.client.model.AxolotlModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.animal.axolotl.Axolotl;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Native AdultAxolotlModel.setupAnim: every frame starts from the rest pose (body at y 19.5, half a pixel higher than
 * the 20.0 of 1.21.1) and the swim, hover, crawl, lie-still and play-dead poses are added with the eased factors of the
 * entity's animators, so the axolotl blends between poses over half a second instead of easing every part 5% per
 * frame towards a single pose.
 */
@Mixin(AxolotlModel.class)
public abstract class AxolotlModelMixin {
    @Shadow @Final private ModelPart tail;
    @Shadow @Final private ModelPart leftHindLeg;
    @Shadow @Final private ModelPart rightHindLeg;
    @Shadow @Final private ModelPart leftFrontLeg;
    @Shadow @Final private ModelPart rightFrontLeg;
    @Shadow @Final private ModelPart body;
    @Shadow @Final private ModelPart head;
    @Shadow @Final private ModelPart topGills;
    @Shadow @Final private ModelPart leftGills;
    @Shadow @Final private ModelPart rightGills;

    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/animal/axolotl/Axolotl;FFFFF)V", at = @At("HEAD"), cancellable = true)
    private void vbp$nativeAnim(Axolotl entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, CallbackInfo ci) {
        if (!AdultModels.on() || entity.isBaby() || !(entity instanceof AxolotlAnimators.Holder holder)) {
            return;
        }
        ci.cancel();
        AxolotlAnimators a = holder.vbp$animators();
        float partial = Mth.clamp(ageInTicks - entity.tickCount, 0.0F, 1.0F);
        for (ModelPart p : new ModelPart[]{this.body, this.head, this.tail, this.leftHindLeg, this.rightHindLeg, this.leftFrontLeg, this.rightFrontLeg,
            this.topGills, this.leftGills, this.rightGills}) {
            p.resetPose();
        }
        this.body.y = 19.5F;
        float playingDead = a.factor(AxolotlAnimators.PLAYING_DEAD, partial);
        float inWater = a.factor(AxolotlAnimators.IN_WATER, partial);
        float onGround = a.factor(AxolotlAnimators.ON_GROUND, partial);
        float moving = a.factor(AxolotlAnimators.MOVING, partial);
        float notMoving = 1.0F - moving;
        float mirrored = 1.0F - Math.min(onGround, moving);
        this.body.yRot += netHeadYaw * (float) (Math.PI / 180.0);
        this.vbp$swim(ageInTicks, headPitch, Math.min(moving, inWater));
        this.vbp$hover(ageInTicks, Math.min(notMoving, inWater));
        this.vbp$crawl(ageInTicks, Math.min(moving, onGround));
        this.vbp$layStill(ageInTicks, Math.min(notMoving, onGround));
        this.vbp$playDead(playingDead);
        this.vbp$mirror(mirrored);
    }

    @Unique
    private void vbp$layStill(float ageInTicks, float factor) {
        if (factor <= 1.0E-5F) {
            return;
        }
        float speed = ageInTicks * 0.09F;
        float sin = Mth.sin(speed);
        float cos = Mth.cos(speed);
        float movement = sin * sin - 2.0F * sin;
        float movement2 = cos * cos - 3.0F * sin;
        this.head.xRot += -0.09F * movement * factor;
        this.head.zRot += -0.2F * factor;
        this.tail.yRot += (-0.1F + 0.1F * movement) * factor;
        float gill = (0.6F + 0.05F * movement2) * factor;
        this.topGills.xRot += gill;
        this.leftGills.yRot -= gill;
        this.rightGills.yRot += gill;
        this.leftHindLeg.xRot += 1.1F * factor;
        this.leftHindLeg.yRot += 1.0F * factor;
        this.leftFrontLeg.xRot += 0.8F * factor;
        this.leftFrontLeg.yRot += 2.3F * factor;
        this.leftFrontLeg.zRot -= 0.5F * factor;
    }

    @Unique
    private void vbp$crawl(float ageInTicks, float factor) {
        if (factor <= 1.0E-5F) {
            return;
        }
        float speed = ageInTicks * 0.11F;
        float cos = Mth.cos(speed);
        float hindSway = (cos * cos - 2.0F * cos) / 5.0F;
        float frontSway = 0.7F * cos;
        float headTail = 0.09F * cos * factor;
        this.head.yRot += headTail;
        this.tail.yRot += headTail;
        float gill = (0.6F - 0.08F * (cos * cos + 2.0F * Mth.sin(speed))) * factor;
        this.topGills.xRot += gill;
        this.leftGills.yRot -= gill;
        this.rightGills.yRot += gill;
        float hindX = 0.9424779F * factor;
        float frontX = 1.0995574F * factor;
        this.leftHindLeg.xRot += hindX;
        this.leftHindLeg.yRot += (1.5F - hindSway) * factor;
        this.leftHindLeg.zRot += -0.1F * factor;
        this.leftFrontLeg.xRot += frontX;
        this.leftFrontLeg.yRot += ((float) (Math.PI / 2) - frontSway) * factor;
        this.rightHindLeg.xRot += hindX;
        this.rightHindLeg.yRot += (-1.0F - hindSway) * factor;
        this.rightFrontLeg.xRot += frontX;
        this.rightFrontLeg.yRot += ((float) (-Math.PI / 2) - frontSway) * factor;
    }

    @Unique
    private void vbp$hover(float ageInTicks, float factor) {
        if (factor <= 1.0E-5F) {
            return;
        }
        float speed = ageInTicks * 0.075F;
        float cos = Mth.cos(speed);
        float sin = Mth.sin(speed) * 0.15F;
        float bodyX = (-0.15F + 0.075F * cos) * factor;
        this.body.xRot += bodyX;
        this.body.y -= sin * factor;
        this.head.xRot -= bodyX;
        this.topGills.xRot += 0.2F * cos * factor;
        float gillY = (-0.3F * cos - 0.19F) * factor;
        this.leftGills.yRot += gillY;
        this.rightGills.yRot -= gillY;
        this.leftHindLeg.xRot += ((float) (Math.PI * 3.0 / 4.0) - cos * 0.11F) * factor;
        this.leftHindLeg.yRot += 0.47123894F * factor;
        this.leftHindLeg.zRot += 1.7278761F * factor;
        this.leftFrontLeg.xRot += ((float) (Math.PI / 4) - cos * 0.2F) * factor;
        this.leftFrontLeg.yRot += 2.042035F * factor;
        this.tail.yRot += 0.5F * cos * factor;
    }

    @Unique
    private void vbp$swim(float ageInTicks, float xRot, float factor) {
        if (factor <= 1.0E-5F) {
            return;
        }
        float speed = ageInTicks * 0.33F;
        float sin = Mth.sin(speed);
        float cos = Mth.cos(speed);
        float sway = 0.13F * sin;
        this.body.xRot += (xRot * (float) (Math.PI / 180.0) + sway) * factor;
        this.head.xRot -= sway * 1.8F * factor;
        this.body.y -= 0.45F * cos * factor;
        this.topGills.xRot += (-0.5F * sin - 0.8F) * factor;
        float gillY = (0.3F * sin + 0.9F) * factor;
        this.leftGills.yRot += gillY;
        this.rightGills.yRot -= gillY;
        this.tail.yRot += 0.3F * Mth.cos(speed * 0.9F) * factor;
        this.leftHindLeg.xRot += 1.8849558F * factor;
        this.leftHindLeg.yRot += -0.4F * sin * factor;
        this.leftHindLeg.zRot += (float) (Math.PI / 2) * factor;
        this.leftFrontLeg.xRot += 1.8849558F * factor;
        this.leftFrontLeg.yRot += (-0.2F * cos - 0.1F) * factor;
        this.leftFrontLeg.zRot += (float) (Math.PI / 2) * factor;
    }

    @Unique
    private void vbp$playDead(float factor) {
        if (factor <= 1.0E-5F) {
            return;
        }
        this.leftHindLeg.xRot += 1.4137167F * factor;
        this.leftHindLeg.yRot += 1.0995574F * factor;
        this.leftHindLeg.zRot += (float) (Math.PI / 4) * factor;
        this.leftFrontLeg.xRot += (float) (Math.PI / 4) * factor;
        this.leftFrontLeg.yRot += 2.042035F * factor;
        this.body.xRot += -0.15F * factor;
        this.body.zRot += 0.35F * factor;
    }

    @Unique
    private void vbp$mirror(float factor) {
        if (factor <= 1.0E-5F) {
            return;
        }
        this.rightHindLeg.xRot += this.leftHindLeg.xRot * factor;
        this.rightHindLeg.yRot += -this.leftHindLeg.yRot * factor;
        this.rightHindLeg.zRot += -this.leftHindLeg.zRot * factor;
        this.rightFrontLeg.xRot += this.leftFrontLeg.xRot * factor;
        this.rightFrontLeg.yRot += -this.leftFrontLeg.yRot * factor;
        this.rightFrontLeg.zRot += -this.leftFrontLeg.zRot * factor;
    }
}
