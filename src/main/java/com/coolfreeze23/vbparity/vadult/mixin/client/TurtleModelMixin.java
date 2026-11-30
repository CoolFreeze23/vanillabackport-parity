package com.coolfreeze23.vbparity.vadult.mixin.client;

import com.coolfreeze23.vbparity.vadult.AdultModels;
import net.minecraft.client.model.QuadrupedModel;
import net.minecraft.client.model.TurtleModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.animal.Turtle;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Native TurtleModel.setupAnim: the quadruped leg swing stays on every leg (1.21.1 zeroes the front legs' and, on land,
 * the hind legs' x rotation) and the swim/walk strokes are added on top; a turtle carrying an egg is lifted one pixel
 * (1.21.1: 1.28 px).
 */
@Mixin(TurtleModel.class)
public abstract class TurtleModelMixin<T extends Turtle> extends QuadrupedModel<T> {
    protected TurtleModelMixin(ModelPart root) {
        super(root, true, 120.0F, 0.0F, 9.0F, 6.0F, 120);
    }

    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/animal/Turtle;FFFFF)V", at = @At("TAIL"))
    private void vbp$nativeLegs(T entity, float pos, float speed, float ageInTicks, float netHeadYaw, float headPitch, CallbackInfo ci) {
        if (!AdultModels.on()) {
            return;
        }
        float a = Mth.cos(pos * 0.6662F) * 1.4F * speed;
        float b = Mth.cos(pos * 0.6662F + (float) Math.PI) * 1.4F * speed;
        this.rightHindLeg.setRotation(a, 0.0F, 0.0F);
        this.leftHindLeg.setRotation(b, 0.0F, 0.0F);
        this.rightFrontLeg.setRotation(b, 0.0F, 0.0F);
        this.leftFrontLeg.setRotation(a, 0.0F, 0.0F);
        if (!entity.isInWater() && entity.onGround()) {
            float layEgg = entity.isLayingEgg() ? 4.0F : 1.0F;
            float amplitude = entity.isLayingEgg() ? 2.0F : 1.0F;
            float swingPos = pos * 5.0F;
            float front = Mth.cos(layEgg * swingPos);
            float hind = Mth.cos(swingPos);
            this.rightFrontLeg.yRot = -front * 8.0F * speed * amplitude;
            this.leftFrontLeg.yRot = front * 8.0F * speed * amplitude;
            this.rightHindLeg.yRot = -hind * 3.0F * speed;
            this.leftHindLeg.yRot = hind * 3.0F * speed;
        } else {
            float swing = Mth.cos(pos * 0.6662F * 0.6F) * 0.5F * speed;
            this.rightHindLeg.xRot = swing;
            this.leftHindLeg.xRot = -swing;
            this.rightFrontLeg.zRot = -swing;
            this.leftFrontLeg.zRot = swing;
        }
    }

    @ModifyConstant(method = "renderToBuffer", constant = @Constant(floatValue = -0.08F))
    private float vbp$eggLift(float value) {
        return AdultModels.on() ? -0.0625F : value;
    }
}
