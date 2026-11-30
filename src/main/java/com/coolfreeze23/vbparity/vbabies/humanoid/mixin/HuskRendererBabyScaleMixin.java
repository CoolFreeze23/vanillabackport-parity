package com.coolfreeze23.vbparity.vbabies.humanoid.mixin;

import com.coolfreeze23.vbparity.variants.client.BabyRendering;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.HuskRenderer;
import net.minecraft.world.entity.monster.Zombie;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** CL-11: the native baby husk is the plain baby zombie mesh, without the 1.0625 renderer scale. */
@Mixin(HuskRenderer.class)
public abstract class HuskRendererBabyScaleMixin {
    @Inject(method = "scale(Lnet/minecraft/world/entity/monster/Zombie;Lcom/mojang/blaze3d/vertex/PoseStack;F)V", at = @At("HEAD"), cancellable = true)
    private void vbp$noBabyScale(Zombie entity, PoseStack poseStack, float partialTick, CallbackInfo ci) {
        if (this instanceof BabyRendering.KitHolder holder && holder.vbp$kit() != null && holder.vbp$kit().skipScale(entity)) {
            ci.cancel();
        }
    }
}
