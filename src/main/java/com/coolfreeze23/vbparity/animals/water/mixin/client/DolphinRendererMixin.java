package com.coolfreeze23.vbparity.animals.water.mixin.client;

import com.coolfreeze23.vbparity.animals.water.client.WaterBabyClient;
import net.minecraft.client.renderer.entity.DolphinRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.animal.Dolphin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** PAS-GW-04: native DolphinRenderer baby texture. */
@Mixin(DolphinRenderer.class)
public abstract class DolphinRendererMixin {
    @Inject(method = "getTextureLocation(Lnet/minecraft/world/entity/animal/Dolphin;)Lnet/minecraft/resources/ResourceLocation;", at = @At("HEAD"), cancellable = true)
    private void vbp$babyTexture(Dolphin entity, CallbackInfoReturnable<ResourceLocation> cir) {
        if (entity.isBaby()) {
            cir.setReturnValue(WaterBabyClient.DOLPHIN_BABY_TEXTURE);
        }
    }
}
