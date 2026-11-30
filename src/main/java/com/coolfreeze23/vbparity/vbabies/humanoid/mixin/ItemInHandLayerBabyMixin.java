package com.coolfreeze23.vbparity.vbabies.humanoid.mixin;

import com.coolfreeze23.vbparity.vbabies.humanoid.HumanoidBabies;
import com.coolfreeze23.vbparity.vbabies.humanoid.NativeBabyHumanoid;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * CL-11: native ItemInHandLayer for babies: no 1.21.1 young half-scale, and the native baby hand offset
 * (0, 1, -4.5)/16 instead of (+-1, 2, -10)/16. Items keep their full size, as native.
 */
@Mixin(ItemInHandLayer.class)
public abstract class ItemInHandLayerBabyMixin {
    @Unique
    private boolean vbp$nativeBaby() {
        return ((RenderLayer<?, ?>) (Object) this).getParentModel() instanceof NativeBabyHumanoid && HumanoidBabies.on();
    }

    @ModifyExpressionValue(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/LivingEntity;FFFFFF)V",
        at = @At(value = "FIELD", target = "Lnet/minecraft/client/model/EntityModel;young:Z"))
    private boolean vbp$noYoungScale(boolean young) {
        return young && !this.vbp$nativeBaby();
    }

    @WrapOperation(method = "renderArmWithItem", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;translate(FFF)V"))
    private void vbp$babyOffset(PoseStack poseStack, float x, float y, float z, Operation<Void> original) {
        if (this.vbp$nativeBaby()) {
            original.call(poseStack, 0.0F, 1.0F / 16.0F, -4.5F / 16.0F);
        } else {
            original.call(poseStack, x, y, z);
        }
    }
}
