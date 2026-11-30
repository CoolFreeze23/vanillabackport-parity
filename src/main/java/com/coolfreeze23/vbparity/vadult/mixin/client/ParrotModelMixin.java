package com.coolfreeze23.vbparity.vadult.mixin.client;

import com.coolfreeze23.vbparity.vadult.AdultModels;
import net.minecraft.client.model.ParrotModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.animal.Parrot;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Native ParrotModel: a sitting parrot's legs drop 1.9 px and fold a quarter turn (as the 1.21.1 game jar does; the
 * recompiled development jar drops them 1 px and 1 radian, so the legs are set absolutely), and the
 * party dance follows the interpolated age (1.21.1 steps it once per tick with tickCount) with the tail at its rest tilt.
 */
@Mixin(ParrotModel.class)
public abstract class ParrotModelMixin {
    @Shadow @Final private ModelPart body;
    @Shadow @Final private ModelPart tail;
    @Shadow @Final private ModelPart leftWing;
    @Shadow @Final private ModelPart rightWing;
    @Shadow @Final private ModelPart head;
    @Shadow @Final private ModelPart leftLeg;
    @Shadow @Final private ModelPart rightLeg;
    @Unique
    private float vbp$partial;

    @Inject(method = "prepareMobModel(Lnet/minecraft/world/entity/animal/Parrot;FFF)V", at = @At("HEAD"))
    private void vbp$capturePartial(Parrot entity, float limbSwing, float limbSwingAmount, float partialTick, CallbackInfo ci) {
        this.vbp$partial = partialTick;
    }

    @Inject(method = "prepare", at = @At("TAIL"))
    private void vbp$sittingLegs(ParrotModel.State state, CallbackInfo ci) {
        if (state == ParrotModel.State.SITTING && AdultModels.on()) {
            // Absolute values: the 1.21.1 game jar already adds 1.9 and pi/2 here; only the recompiled development
            // jar adds 1 and 1 (a decompiler artefact), so adding the difference would double it in the real game.
            this.leftLeg.y = 22.0F + 1.9F;
            this.rightLeg.y = 22.0F + 1.9F;
            this.leftLeg.xRot = -0.0299F + (float) (Math.PI / 2);
            this.rightLeg.xRot = -0.0299F + (float) (Math.PI / 2);
        }
    }

    @Inject(method = "setupAnim(Lnet/minecraft/client/model/ParrotModel$State;IFFFFF)V", at = @At("TAIL"))
    private void vbp$smoothParty(ParrotModel.State state, int tickCount, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch,
                                 CallbackInfo ci) {
        if (state != ParrotModel.State.PARTY || !AdultModels.on()) {
            return;
        }
        float age = tickCount + this.vbp$partial;
        float x = Mth.cos(age);
        float y = Mth.sin(age);
        this.head.x = x;
        this.head.y = 15.69F + y;
        this.head.zRot = Mth.sin(age) * 0.4F;
        this.body.x = x;
        this.body.y = 16.5F + y;
        this.leftWing.x = 1.5F + x;
        this.leftWing.y = 16.94F + y;
        this.rightWing.x = -1.5F + x;
        this.rightWing.y = 16.94F + y;
        this.tail.x = x;
        this.tail.y = 21.07F + y;
        // Native starts every frame from the rest pose; 1.21.1 leaves the tail tilt of whatever parrot was drawn before.
        this.tail.xRot = 1.015F;
    }
}
