package com.coolfreeze23.vbparity.vengine.mixin.client;

import com.coolfreeze23.vbparity.vengine.BakedBedsSigns;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.SignRenderer;
import net.minecraft.world.level.block.SignBlock;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.WoodType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * CL-18: a baked sign (standing, wall or hanging; HangingSignRenderer extends SignRenderer) has its board drawn by its
 * block model; the renderer keeps drawing the text, like native StandingSignRenderer / HangingSignRenderer.
 */
@Mixin(SignRenderer.class)
public abstract class SignRendererBakedMixin {
    @WrapOperation(method = "renderSignWithText", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/renderer/blockentity/SignRenderer;renderSign(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;IILnet/minecraft/world/level/block/state/properties/WoodType;Lnet/minecraft/client/model/Model;)V"))
    private void vbp$bakedBoard(SignRenderer renderer, PoseStack poseStack, MultiBufferSource buffer, int light, int overlay, WoodType woodType, Model model,
                                Operation<Void> original, SignBlockEntity sign, PoseStack poseStackArg, MultiBufferSource bufferArg, int lightArg, int overlayArg,
                                BlockState state, SignBlock signBlock, WoodType woodTypeArg, Model modelArg) {
        if (sign.getLevel() != null && BakedBedsSigns.baked(state.getBlock())) {
            return;
        }
        original.call(renderer, poseStack, buffer, light, overlay, woodType, model);
    }
}
