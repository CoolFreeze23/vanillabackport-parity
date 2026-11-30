package com.coolfreeze23.vbparity.vbabies.humanoid.mixin;

import com.coolfreeze23.vbparity.vbabies.humanoid.HumanoidBabies;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.ElytraModel;
import net.minecraft.client.renderer.entity.layers.ElytraLayer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * CL-11: native elytra_baby layer is the elytra mesh under MeshTransformer.scaling(0.5) (root y 24.016 x 0.5 = 12.008);
 * 1.21.1 young scaling puts it at 12.0. Shift baby elytras down by the 0.008 model units.
 */
@Mixin(ElytraLayer.class)
public abstract class ElytraLayerBabyMixin {
    @WrapOperation(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/LivingEntity;FFFFFF)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/model/ElytraModel;renderToBuffer(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;II)V"))
    private void vbp$babyOffset(ElytraModel<?> model, PoseStack poseStack, VertexConsumer buffer, int light, int overlay, Operation<Void> original,
                                @Local(argsOnly = true) LivingEntity entity) {
        if (entity.isBaby() && HumanoidBabies.on()) {
            poseStack.translate(0.0F, 0.008F / 16.0F, 0.0F);
        }
        original.call(model, poseStack, buffer, light, overlay);
    }
}
