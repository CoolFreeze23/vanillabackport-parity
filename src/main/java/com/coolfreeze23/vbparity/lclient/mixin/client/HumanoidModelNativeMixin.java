package com.coolfreeze23.vbparity.lclient.mixin.client;

import com.blackgear.vanillabackport.common.level.components.SwingAnimationType;
import com.coolfreeze23.vbparity.lclient.LClient;
import com.coolfreeze23.vbparity.lclient.client.NativeSwing;
import com.coolfreeze23.vbparity.rng.NativeMth;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.model.AgeableListModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Native 26.2 HumanoidModel details for every humanoid, adult and baby (switch native_mob_models):
 * <ul>
 * <li>gliding: the head looks 45 degrees down and the limb swing slows with speed from the first tick of fall flying
 * (state.isFallFlying); 1.21.1 waited until the fifth tick;</li>
 * <li>swimming: the head always eases toward the 45-degree swim angle by the swim amount (rotLerp); 1.21.1 eased it back
 * to the look pitch while the entity was not visually swimming, so a mob leaving the water snapped its head;</li>
 * <li>the attack arm is the main arm unless the off hand swung;</li>
 * <li>an item with {@code swing_animation} type {@code none} twists the body and shifts the arms like any swing but
 * does not swing the arm.</li>
 * </ul>
 */
@Mixin(value = HumanoidModel.class, priority = 950)
public abstract class HumanoidModelNativeMixin<T extends LivingEntity> extends AgeableListModel<T> {
    @Shadow
    @Final
    public ModelPart rightArm;
    @Shadow
    @Final
    public ModelPart leftArm;
    @Shadow
    @Final
    public ModelPart body;

    @ModifyExpressionValue(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getFallFlyingTicks()I"))
    private int vbp$glideFromFirstTick(int ticks, @Local(argsOnly = true) LivingEntity entity) {
        if (!LClient.mobModels()) {
            return ticks;
        }
        return entity.isFallFlying() ? Math.max(ticks, 5) : 0;
    }

    @ModifyExpressionValue(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;isVisuallySwimming()Z"))
    private boolean vbp$swimHeadAlwaysEases(boolean swimming) {
        return swimming || LClient.mobModels();
    }

    @Inject(method = "getAttackArm", at = @At("HEAD"), cancellable = true)
    private void vbp$nativeAttackArm(T entity, CallbackInfoReturnable<HumanoidArm> cir) {
        if (LClient.mobModels()) {
            cir.setReturnValue(NativeSwing.attackArm(entity));
        }
    }

    @Inject(method = "setupAttackAnimation", at = @At("HEAD"), cancellable = true)
    private void vbp$noneSwing(T entity, float ageInTicks, CallbackInfo ci) {
        if (this.attackTime <= 0.0F || !LClient.mobModels() || NativeSwing.swingType(entity) != SwingAnimationType.NONE) {
            return;
        }
        HumanoidArm attackArm = NativeSwing.attackArm(entity);
        this.body.yRot = NativeMth.sin(Mth.sqrt(this.attackTime) * (float) (Math.PI * 2)) * 0.2F;
        if (attackArm == HumanoidArm.LEFT) {
            this.body.yRot *= -1.0F;
        }
        this.rightArm.z = NativeMth.sin(this.body.yRot) * 5.0F;
        this.rightArm.x = -NativeMth.cos(this.body.yRot) * 5.0F;
        this.leftArm.z = -NativeMth.sin(this.body.yRot) * 5.0F;
        this.leftArm.x = NativeMth.cos(this.body.yRot) * 5.0F;
        this.rightArm.yRot = this.rightArm.yRot + this.body.yRot;
        this.leftArm.yRot = this.leftArm.yRot + this.body.yRot;
        this.leftArm.xRot = this.leftArm.xRot + this.body.yRot;
        ci.cancel();
    }
}
