package com.coolfreeze23.vbparity.hostile.mixin.client;

import com.coolfreeze23.vbparity.hostile.client.NativeBreezeAnimation;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.client.model.BreezeModel;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.monster.breeze.Breeze;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * HOS-P17: the current game's {@code BreezeModel.setupAnim}: no procedural wind/head/rod motion (the looping IDLE
 * animation does it), and the native IDLE, SHOOT, SLIDE, SLIDE_BACK, INHALE and 0.5 s JUMP keyframes.
 */
@Mixin(BreezeModel.class)
public abstract class BreezeModelMixin<T extends Breeze> extends HierarchicalModel<T> {
    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/monster/breeze/Breeze;FFFFF)V", at = @At("HEAD"), cancellable = true)
    private void vbp$nativeAnimations(T entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch,
                                      CallbackInfo ci) {
        if (!ParityConfig.NATIVE_BREEZE_ANIMATIONS.get()) {
            return;
        }
        ci.cancel();
        this.root().getAllParts().forEach(ModelPart::resetPose);
        this.animate(entity.idle, NativeBreezeAnimation.IDLE, ageInTicks);
        this.animate(entity.shoot, NativeBreezeAnimation.SHOOT, ageInTicks);
        this.animate(entity.slide, NativeBreezeAnimation.SLIDE, ageInTicks);
        this.animate(entity.slideBack, NativeBreezeAnimation.SLIDE_BACK, ageInTicks);
        this.animate(entity.inhale, NativeBreezeAnimation.INHALE, ageInTicks);
        this.animate(entity.longJump, NativeBreezeAnimation.JUMP, ageInTicks);
    }
}
