package com.coolfreeze23.vbparity.vengine.mixin.client;

import com.coolfreeze23.vbparity.vengine.BakedBedsSigns;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BedRenderer;
import net.minecraft.world.level.block.entity.BedBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** CL-18: a baked bed in the world is drawn by its block model; the renderer only draws bed items (no level). */
@Mixin(BedRenderer.class)
public abstract class BedRendererBakedMixin {
    @Inject(method = "render(Lnet/minecraft/world/level/block/entity/BedBlockEntity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V",
        at = @At("HEAD"), cancellable = true)
    private void vbp$bakedInWorld(BedBlockEntity bed, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int light, int overlay, CallbackInfo ci) {
        if (bed.getLevel() != null && BakedBedsSigns.baked(bed.getBlockState().getBlock())) {
            ci.cancel();
        }
    }
}
