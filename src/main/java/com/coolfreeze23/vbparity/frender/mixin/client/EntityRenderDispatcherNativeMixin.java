package com.coolfreeze23.vbparity.frender.mixin.client;

import com.coolfreeze23.vbparity.frender.FRender;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * FIN-RENDER-06: the shadow reaches {@code min(strength / 0.5 - 1, radius)} blocks below the entity, as native
 * EntityRenderer.extractShadow (1.21.1: {@code min(strength / 0.5, radius)}); the per-block alpha was already the same.
 * FIN-RENDER-07: the burning-entity flames keep the entity's sky light with block light 15
 * (native FlameFeatureRenderer: LightCoordsUtil.withBlock(lightCoords, 15)); 1.21.1 used a fixed 240 (sky 0).
 */
@Mixin(EntityRenderDispatcher.class)
public abstract class EntityRenderDispatcherNativeMixin {
    /** Light of the entity whose flames are being drawn, or -1 outside renderFlame. Render thread only. */
    @Unique
    private static int vbp$flameLight = -1;

    @ModifyExpressionValue(method = "renderShadow", at = @At(value = "INVOKE", target = "Ljava/lang/Math;min(FF)F"))
    private static float vbp$nativeShadowDepth(float depth, @Local(argsOnly = true, ordinal = 0) float weight, @Local(argsOnly = true, ordinal = 2) float size) {
        return FRender.entityShadows() ? Math.min(weight / 0.5F - 1.0F, size) : depth;
    }

    @WrapOperation(
        method = "render(Lnet/minecraft/world/entity/Entity;DDDFFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
        at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/entity/EntityRenderDispatcher;renderFlame(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/world/entity/Entity;Lorg/joml/Quaternionf;)V")
    )
    private void vbp$flameLight(EntityRenderDispatcher self, PoseStack poseStack, MultiBufferSource buffer, Entity entity, Quaternionf rotation,
                                Operation<Void> original, @Local(argsOnly = true) int packedLight) {
        vbp$flameLight = FRender.fireOverlayLight() ? packedLight & 0xFF0000 | 15 << 4 : -1;
        try {
            original.call(self, poseStack, buffer, entity, rotation);
        } finally {
            vbp$flameLight = -1;
        }
    }

    @ModifyArg(
        method = "fireVertex",
        at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/VertexConsumer;setLight(I)Lcom/mojang/blaze3d/vertex/VertexConsumer;")
    )
    private static int vbp$nativeFlameLight(int light) {
        return vbp$flameLight >= 0 ? vbp$flameLight : light;
    }
}
