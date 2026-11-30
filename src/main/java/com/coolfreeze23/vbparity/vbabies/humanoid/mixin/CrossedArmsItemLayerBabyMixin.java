package com.coolfreeze23.vbparity.vbabies.humanoid.mixin;

import com.coolfreeze23.vbparity.vbabies.humanoid.BabyVillagerModel;
import com.coolfreeze23.vbparity.vbabies.humanoid.HumanoidBabies;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.CrossedArmsItemLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * CL-11: native CrossedArmsItemLayer for the baby villager: the item follows the baby mesh arms part
 * (VillagerModel.translateToArms), then rotate 0.75, scale 1.07, translate (0, 0.13, -0.34), rotate PI; full size.
 */
@Mixin(CrossedArmsItemLayer.class)
public abstract class CrossedArmsItemLayerBabyMixin {
    @Shadow
    @Final
    private ItemInHandRenderer itemInHandRenderer;

    @Inject(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/LivingEntity;FFFFFF)V",
        at = @At("HEAD"), cancellable = true)
    private void vbp$babyArms(PoseStack poseStack, MultiBufferSource buffer, int light, LivingEntity entity, float limbSwing, float limbSwingAmount,
                              float partialTicks, float ageInTicks, float netHeadYaw, float headPitch, CallbackInfo ci) {
        if (((RenderLayer<?, ?>) (Object) this).getParentModel() instanceof BabyVillagerModel baby && HumanoidBabies.on()) {
            ci.cancel();
            poseStack.pushPose();
            baby.root().translateAndRotate(poseStack);
            baby.arms().translateAndRotate(poseStack);
            poseStack.mulPose(Axis.XP.rotation(0.75F));
            poseStack.scale(1.07F, 1.07F, 1.07F);
            poseStack.translate(0.0F, 0.13F, -0.34F);
            poseStack.mulPose(Axis.XP.rotation((float) Math.PI));
            this.itemInHandRenderer.renderItem(entity, entity.getItemBySlot(EquipmentSlot.MAINHAND), ItemDisplayContext.GROUND, false, poseStack, buffer, light);
            poseStack.popPose();
        }
    }
}
