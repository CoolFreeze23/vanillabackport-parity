package com.coolfreeze23.vbparity.vmodels.mixin.client;

import com.coolfreeze23.vbparity.vmodels.rabbit.NativeRabbitRendering;
import net.minecraft.client.renderer.entity.RabbitRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.animal.Rabbit;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** CL-11/CL-12: native rabbit textures (rabbit_&lt;variant&gt;.png, 64x64; rabbit_&lt;variant&gt;_baby.png, 32x32). */
@Mixin(RabbitRenderer.class)
public abstract class RabbitRendererMixin {
    @Inject(method = "getTextureLocation(Lnet/minecraft/world/entity/animal/Rabbit;)Lnet/minecraft/resources/ResourceLocation;",
        at = @At("HEAD"), cancellable = true)
    private void vbp$nativeTexture(Rabbit rabbit, CallbackInfoReturnable<ResourceLocation> cir) {
        ResourceLocation texture = NativeRabbitRendering.texture(rabbit);
        if (texture != null) {
            cir.setReturnValue(texture);
        }
    }
}
