package com.coolfreeze23.vbparity.fui.mixin.client;

import com.coolfreeze23.vbparity.fui.ElytraWings;
import com.coolfreeze23.vbparity.fui.FuiSwitches;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.model.ElytraModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.layers.ElytraLayer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * FIN-ITEMS-06: native ElytraModel.setupAnim takes the wing angles from the entity's ElytraAnimationState (eased per
 * tick, interpolated by partial tick) for every entity: players no longer ease per rendered frame, mobs and armor stands
 * no longer snap. The partial tick is the layer's own render argument (third float). The crouch drop of the wings (y = 3) stays from the 1.21.1 setupAnim.
 */
@Mixin(ElytraLayer.class)
public abstract class ElytraLayerWingsMixin {
    @WrapOperation(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/LivingEntity;FFFFFF)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/model/ElytraModel;setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V"))
    private void vbp$tickedWings(ElytraModel<LivingEntity> model, LivingEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks,
                                 float netHeadYaw, float headPitch, Operation<Void> original,
                                 @Local(argsOnly = true, ordinal = 2) float partialTicks) {
        original.call(model, entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
        if (!FuiSwitches.elytraWings()) {
            return;
        }
        ElytraWings wings = (ElytraWings) entity;
        ModelPart left = ((ElytraModelAccessor) model).vbp$leftWing();
        ModelPart right = ((ElytraModelAccessor) model).vbp$rightWing();
        left.xRot = wings.vbp$elytraRotX(partialTicks);
        left.yRot = wings.vbp$elytraRotY(partialTicks);
        left.zRot = wings.vbp$elytraRotZ(partialTicks);
        right.yRot = -left.yRot;
        right.xRot = left.xRot;
        right.zRot = -left.zRot;
    }
}
