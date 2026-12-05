package com.coolfreeze23.vbparity.frender.mixin.client;

import com.coolfreeze23.vbparity.frender.FRender;
import com.coolfreeze23.vbparity.frender.client.NativeGlint;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.resources.model.Material;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.entity.BannerPatternLayers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * FIN-RENDER-05: shields and tridents drawn as items get the current game's entity glint (NativeGlint). A patterned
 * shield's plate gets one glint pass over its base sprite (native ShieldSpecialRenderer) instead of BannerRenderer's
 * item glint.
 */
@Mixin(BlockEntityWithoutLevelRenderer.class)
public abstract class BlockEntityWithoutLevelRendererGlintMixin {
    @WrapOperation(
        method = "renderByItem",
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

    @WrapOperation(
        method = "renderByItem",
        at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/blockentity/BannerRenderer;renderPatterns(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;IILnet/minecraft/client/model/geom/ModelPart;Lnet/minecraft/client/resources/model/Material;ZLnet/minecraft/world/item/DyeColor;Lnet/minecraft/world/level/block/entity/BannerPatternLayers;Z)V")
    )
    private void vbp$nativeShieldPlateGlint(PoseStack poseStack, MultiBufferSource buffer, int light, int overlay, ModelPart plate, Material material,
                                            boolean banner, DyeColor baseColor, BannerPatternLayers patterns, boolean glint, Operation<Void> original) {
        if (!FRender.glintScale()) {
            original.call(poseStack, buffer, light, overlay, plate, material, banner, baseColor, patterns, glint);
            return;
        }
        original.call(poseStack, buffer, light, overlay, plate, material, banner, baseColor, patterns, false);
        if (glint) {
            plate.render(poseStack, material.sprite().wrap(buffer.getBuffer(NativeGlint.ENTITY_GLINT)), light, overlay);
        }
    }
}
