package com.coolfreeze23.vbparity.vbabiesa.mixin.client;

import com.coolfreeze23.vbparity.vbabiesa.NativeBabiesA;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.FoxModel;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.FoxHeldItemLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.Fox;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * CL-11: native FoxHeldItemLayer for a baby on the baby model: move to the head pivot first, then scale by 0.75
 * (1.21.1 scaled first and added a (0, 0.5, 0.209375) offset for its scaled-down adult model).
 */
@Mixin(FoxHeldItemLayer.class)
public abstract class FoxHeldItemLayerBabyMixin extends RenderLayer<Fox, FoxModel<Fox>> {
    @Shadow
    @Final
    private ItemInHandRenderer itemInHandRenderer;

    protected FoxHeldItemLayerBabyMixin(RenderLayerParent<Fox, FoxModel<Fox>> renderer) {
        super(renderer);
    }

    @Inject(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/animal/Fox;FFFFFF)V",
        at = @At("HEAD"), cancellable = true)
    private void vbp$babyHeldItem(PoseStack poseStack, MultiBufferSource buffer, int packedLight, Fox fox, float limbSwing, float limbSwingAmount,
                                  float partialTicks, float ageInTicks, float netHeadYaw, float headPitch, CallbackInfo ci) {
        if (!NativeBabiesA.on(fox)) {
            return;
        }
        ci.cancel();
        ItemStack item = fox.getItemBySlot(EquipmentSlot.MAINHAND);
        if (item.isEmpty()) {
            return;
        }
        boolean sleeping = fox.isSleeping();
        FoxModel<Fox> model = this.getParentModel();
        poseStack.pushPose();
        poseStack.translate(model.head.x / 16.0F, model.head.y / 16.0F, model.head.z / 16.0F);
        poseStack.scale(0.75F, 0.75F, 0.75F);
        poseStack.mulPose(Axis.ZP.rotation(fox.getHeadRollAngle(partialTicks)));
        poseStack.mulPose(Axis.YP.rotationDegrees(netHeadYaw));
        poseStack.mulPose(Axis.XP.rotationDegrees(headPitch));
        if (sleeping) {
            poseStack.translate(0.4F, 0.26F, 0.15F);
        } else {
            poseStack.translate(0.06F, 0.26F, -0.5F);
        }
        poseStack.mulPose(Axis.XP.rotationDegrees(90.0F));
        if (sleeping) {
            poseStack.mulPose(Axis.ZP.rotationDegrees(90.0F));
        }
        this.itemInHandRenderer.renderItem(fox, item, ItemDisplayContext.GROUND, false, poseStack, buffer, packedLight);
        poseStack.popPose();
    }
}
