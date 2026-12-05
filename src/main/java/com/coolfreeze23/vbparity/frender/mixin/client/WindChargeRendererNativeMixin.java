package com.coolfreeze23.vbparity.frender.mixin.client;

import com.coolfreeze23.vbparity.frender.FRender;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.renderer.entity.WindChargeRenderer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * FIN-RENDER-12: native WindChargeRenderer has no near-camera test; a player's wind charge is hidden by
 * WindCharge.shouldRenderAtSqrDistance (camera position), a breeze's wind charge never.
 */
@Mixin(WindChargeRenderer.class)
public abstract class WindChargeRendererNativeMixin {
    @WrapOperation(
        method = "render(Lnet/minecraft/world/entity/projectile/windcharge/AbstractWindCharge;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;distanceToSqr(Lnet/minecraft/world/entity/Entity;)D")
    )
    private double vbp$cameraDistance(Entity camera, Entity entity, Operation<Double> original) {
        return FRender.entityCulling() ? Double.MAX_VALUE : original.call(camera, entity);
    }
}
