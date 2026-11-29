package com.coolfreeze23.vbparity.vbabies.mixin.client;

import com.coolfreeze23.vbparity.variants.client.BabyRendering;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.StriderRenderer;
import net.minecraft.world.entity.monster.Strider;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** CL-11: the native baby model is already baby-sized; skip this renderer's own scale for it (polar bear 1.2, strider ageScale). */
@Mixin(StriderRenderer.class)
public abstract class StriderRendererBabyScaleMixin {
    @Inject(method = "scale(Lnet/minecraft/world/entity/monster/Strider;Lcom/mojang/blaze3d/vertex/PoseStack;F)V", at = @At("HEAD"), cancellable = true)
    private void vbp$noBabyScale(Strider entity, PoseStack poseStack, float partialTick, CallbackInfo ci) {
        if (this instanceof BabyRendering.KitHolder holder && holder.vbp$kit() != null && holder.vbp$kit().skipScale(entity)) {
            ci.cancel();
        }
    }
}
