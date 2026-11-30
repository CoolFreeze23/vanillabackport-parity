package com.coolfreeze23.vbparity.vbabies.humanoid.mixin;

import com.coolfreeze23.vbparity.variants.client.BabyRendering;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.VillagerRenderer;
import net.minecraft.world.entity.npc.Villager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** CL-11: the native baby villager mesh is drawn unscaled (1.21.1: 0.9375 x ageScale). */
@Mixin(VillagerRenderer.class)
public abstract class VillagerRendererBabyScaleMixin {
    @Inject(method = "scale(Lnet/minecraft/world/entity/npc/Villager;Lcom/mojang/blaze3d/vertex/PoseStack;F)V", at = @At("HEAD"), cancellable = true)
    private void vbp$noBabyScale(Villager entity, PoseStack poseStack, float partialTick, CallbackInfo ci) {
        if (this instanceof BabyRendering.KitHolder holder && holder.vbp$kit() != null && holder.vbp$kit().skipScale(entity)) {
            ci.cancel();
        }
    }
}
