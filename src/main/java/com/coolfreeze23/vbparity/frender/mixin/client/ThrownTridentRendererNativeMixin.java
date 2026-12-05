package com.coolfreeze23.vbparity.frender.mixin.client;

import com.coolfreeze23.vbparity.frender.FRender;
import com.coolfreeze23.vbparity.frender.client.NativeGlint;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.ThrownTridentRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** FIN-RENDER-05: a thrown enchanted trident shimmers with the current game's entity glint (NativeGlint). */
@Mixin(ThrownTridentRenderer.class)
public abstract class ThrownTridentRendererNativeMixin {
    @WrapOperation(
        method = "render(Lnet/minecraft/world/entity/projectile/ThrownTrident;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
        at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/entity/ItemRenderer;getFoilBufferDirect(Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/client/renderer/RenderType;ZZ)Lcom/mojang/blaze3d/vertex/VertexConsumer;")
    )
    private VertexConsumer vbp$nativeGlint(MultiBufferSource buffer, RenderType renderType, boolean noEntity, boolean withGlint,
                                           Operation<VertexConsumer> original) {
        if (FRender.glintScale()) {
            return NativeGlint.foilBuffer(buffer, renderType, withGlint);
        }
        return original.call(buffer, renderType, noEntity, withGlint);
    }
}
