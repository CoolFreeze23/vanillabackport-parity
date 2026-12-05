package com.coolfreeze23.vbparity.frender.mixin.client;

import com.coolfreeze23.vbparity.frender.client.NativeLeashCulling;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * FIN-RENDER-12: thrown items, eyes of ender and fireballs are hidden near the camera by their native
 * shouldRenderAtSqrDistance (distance to the camera position), so the renderer's camera-entity test is dropped.
 */
@Mixin(ThrownItemRenderer.class)
public abstract class ThrownItemRendererNativeMixin {
    @WrapOperation(
        method = "render(Lnet/minecraft/world/entity/Entity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;distanceToSqr(Lnet/minecraft/world/entity/Entity;)D")
    )
    private double vbp$cameraDistance(Entity camera, Entity entity, Operation<Double> original) {
        return NativeLeashCulling.nativeNearCamera(entity) ? Double.MAX_VALUE : original.call(camera, entity);
    }
}
