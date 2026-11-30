package com.coolfreeze23.vbparity.vbabiesa.mixin.client;

import com.coolfreeze23.vbparity.variants.client.BabyRendering;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.AbstractHorseRenderer;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * CL-11: native renders horse, donkey and mule foals with their own baby mesh and no renderer scale (native bakes the
 * adult 1.1 / 0.87 / 0.92 scales into the adult meshes); skip 1.21.1's AbstractHorseRenderer scale for them.
 */
@Mixin(AbstractHorseRenderer.class)
public abstract class AbstractHorseRendererBabyScaleMixin {
    @Inject(method = "scale(Lnet/minecraft/world/entity/animal/horse/AbstractHorse;Lcom/mojang/blaze3d/vertex/PoseStack;F)V", at = @At("HEAD"), cancellable = true)
    private void vbp$noBabyScale(AbstractHorse entity, PoseStack poseStack, float partialTick, CallbackInfo ci) {
        if (this instanceof BabyRendering.KitHolder holder && holder.vbp$kit() != null && holder.vbp$kit().skipScale(entity)) {
            ci.cancel();
        }
    }
}
