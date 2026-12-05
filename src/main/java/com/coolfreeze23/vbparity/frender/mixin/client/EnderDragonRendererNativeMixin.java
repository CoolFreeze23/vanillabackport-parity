package com.coolfreeze23.vbparity.frender.mixin.client;

import com.coolfreeze23.vbparity.frender.FRender;
import com.coolfreeze23.vbparity.frender.client.NativeDragonDeath;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.entity.EnderDragonRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** FIN-RENDER-15: the dying dragon dissolves in native pixel order, smoothly per frame, without the red hurt flash. */
@Mixin(EnderDragonRenderer.class)
public abstract class EnderDragonRendererNativeMixin {
    private static final String RENDER =
        "render(Lnet/minecraft/world/entity/boss/enderdragon/EnderDragon;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V";

    @ModifyArg(method = RENDER, at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/renderer/RenderType;dragonExplosionAlpha(Lnet/minecraft/resources/ResourceLocation;)Lnet/minecraft/client/renderer/RenderType;"))
    private ResourceLocation vbp$invertedMask(ResourceLocation texture) {
        return FRender.dragonDeath() ? NativeDragonDeath.INVERTED_MASK : texture;
    }

    @WrapOperation(method = RENDER, at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/renderer/entity/EnderDragonRenderer$DragonModel;renderToBuffer(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;III)V"))
    private void vbp$dissolveAlpha(EnderDragonRenderer.DragonModel model, PoseStack poseStack, VertexConsumer consumer, int light, int overlay, int color,
                                   Operation<Void> original, @Local(argsOnly = true) EnderDragon dragon, @Local(argsOnly = true, ordinal = 1) float partialTicks) {
        int c = FRender.dragonDeath() ? FastColor.ARGB32.color(NativeDragonDeath.vertexAlpha(dragon.dragonDeathTime, partialTicks), -1) : color;
        original.call(model, poseStack, consumer, light, overlay, c);
    }

    @ModifyArg(method = RENDER, at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/renderer/entity/EnderDragonRenderer$DragonModel;renderToBuffer(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;II)V",
        ordinal = 0), index = 3)
    private int vbp$noDyingFlash(int overlay) {
        return FRender.dragonDeath() ? OverlayTexture.NO_OVERLAY : overlay;
    }
}
