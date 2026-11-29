package com.coolfreeze23.vbparity.animals.water.mixin.client;

import com.coolfreeze23.vbparity.animals.water.client.WaterBabyClient;
import net.minecraft.client.renderer.entity.GlowSquidRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.GlowSquid;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** PAS-GW-04: native GlowSquidRenderer baby texture. */
@Mixin(GlowSquidRenderer.class)
public abstract class GlowSquidRendererMixin {
    @Inject(method = "getTextureLocation(Lnet/minecraft/world/entity/GlowSquid;)Lnet/minecraft/resources/ResourceLocation;", at = @At("HEAD"), cancellable = true)
    private void vbp$babyTexture(GlowSquid entity, CallbackInfoReturnable<ResourceLocation> cir) {
        if (entity.isBaby()) {
            cir.setReturnValue(WaterBabyClient.GLOW_SQUID_BABY_TEXTURE);
        }
    }
}
