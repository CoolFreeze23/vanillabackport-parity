package com.coolfreeze23.vbparity.vbabies.humanoid.mixin;

import com.coolfreeze23.vbparity.vbabies.humanoid.BabyArmorRenderer;
import com.coolfreeze23.vbparity.vbabies.humanoid.HumanoidBabies;
import com.coolfreeze23.vbparity.vbabies.humanoid.NativeBabyHumanoid;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** CL-11: native baby armour (baby armour model set, humanoid_baby textures) on the ported humanoid babies. */
@Mixin(HumanoidArmorLayer.class)
public abstract class HumanoidArmorLayerBabyMixin {
    @Inject(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/LivingEntity;FFFFFF)V",
        at = @At("HEAD"), cancellable = true)
    private void vbp$babyArmor(PoseStack poseStack, MultiBufferSource buffer, int light, LivingEntity entity, float limbSwing, float limbSwingAmount,
                               float partialTicks, float ageInTicks, float netHeadYaw, float headPitch, CallbackInfo ci) {
        Object parent = ((RenderLayer<?, ?>) (Object) this).getParentModel();
        if (parent instanceof NativeBabyHumanoid baby && baby.vbp$armor() != null && HumanoidBabies.on()) {
            ci.cancel();
            BabyArmorRenderer.render((HumanoidModel<?>) parent, baby.vbp$armor(), poseStack, buffer, light, entity, limbSwing, limbSwingAmount,
                partialTicks, ageInTicks, netHeadYaw, headPitch);
        }
    }
}
