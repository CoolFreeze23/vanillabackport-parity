package com.coolfreeze23.vbparity.vbabies.mixin.client;

import com.coolfreeze23.vbparity.variants.client.BabyRendering;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** CL-11: the native baby texture that goes with the native baby model chosen by the renderer's kit. */
@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererBabyTextureMixin {
    @WrapOperation(method = "getRenderType", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/renderer/entity/LivingEntityRenderer;getTextureLocation(Lnet/minecraft/world/entity/Entity;)Lnet/minecraft/resources/ResourceLocation;"))
    private ResourceLocation vbp$babyTexture(LivingEntityRenderer<?, ?> renderer, Entity entity, Operation<ResourceLocation> original) {
        if (this instanceof BabyRendering.KitHolder holder && holder.vbp$kit() != null && entity instanceof LivingEntity living) {
            ResourceLocation texture = holder.vbp$kit().texture(living);
            if (texture != null) {
                return texture;
            }
        }
        return original.call(renderer, entity);
    }
}
