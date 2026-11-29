package com.coolfreeze23.vbparity.vbabies.mixin.client;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/**
 * CL-11: native LivingEntityRenderer.extractRenderState passes the walk animation position unchanged for babies;
 * 1.21.1 multiplies it by 3 for every baby ({@code if (entity.isBaby()) f5 *= 3.0F}), so baby legs swing three times
 * as fast as native. This applies to every baby, with or without a native baby model.
 */
@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererBabyWalkMixin {
    @ModifyConstant(method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
        constant = @Constant(floatValue = 3.0F))
    private float vbp$nativeBabyWalk(float three) {
        return ParityConfig.NATIVE_BABY_MODELS.get() ? 1.0F : three;
    }
}
