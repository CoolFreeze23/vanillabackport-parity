package com.coolfreeze23.vbparity.frender.mixin.client;

import com.coolfreeze23.vbparity.frender.client.NativeLeashCulling;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** FIN-RENDER-12: a leashed entity stays drawn while the box spanning it and its holder is in view. */
@Mixin(EntityRenderer.class)
public abstract class EntityRendererLeashCullingMixin {
    @ModifyReturnValue(method = "shouldRender(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/client/renderer/culling/Frustum;DDD)Z", at = @At("RETURN"))
    private boolean vbp$leashSpan(boolean result, Entity entity, Frustum frustum, double camX, double camY, double camZ) {
        return NativeLeashCulling.visible(result, entity, frustum, camX, camY, camZ);
    }
}
