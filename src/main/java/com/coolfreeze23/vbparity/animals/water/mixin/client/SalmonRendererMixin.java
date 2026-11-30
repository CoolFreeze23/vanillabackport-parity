package com.coolfreeze23.vbparity.animals.water.mixin.client;

import com.coolfreeze23.vbparity.animals.water.SalmonSize;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.SalmonRenderer;
import net.minecraft.world.entity.animal.Salmon;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * PAS-GW-05: native SalmonRenderer uses the small (x0.5) and large (x1.5) {@code MeshTransformer.scaling} copies of the
 * salmon model. Scaling the pose here, innermost and before the 1.501 drop, is the same transform. Native also moved
 * the model 7.2 px forward (scaled with the size) in place of 1.21.1's fixed 0.4-block shift, so that shift is
 * replaced by {@code -0.45 * scale}.
 */
@Mixin(SalmonRenderer.class)
public abstract class SalmonRendererMixin {
    @Inject(method = "setupRotations(Lnet/minecraft/world/entity/animal/Salmon;Lcom/mojang/blaze3d/vertex/PoseStack;FFFF)V", at = @At("TAIL"))
    private void vbp$sizeScale(Salmon entity, PoseStack poseStack, float bob, float yBodyRot, float partialTick, float scale, CallbackInfo ci) {
        SalmonSize size = ((SalmonSize.Holder) entity).vbp$renderSize();
        if (size == SalmonSize.MEDIUM) {
            // Native also moved the medium model 7.2 px forward (1.21.1: 6.4 px in setupRotations).
            if (com.coolfreeze23.vbparity.vadult.AdultModels.on()) {
                poseStack.translate(0.0F, 0.0F, -0.05F);
            }
        } else {
            float f = size.scale();
            poseStack.translate(0.0F, 0.0F, 0.4F - 0.45F * f);
            poseStack.scale(f, f, f);
        }
    }
}
