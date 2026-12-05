package com.coolfreeze23.vbparity.fformats.mixin.client;

import com.coolfreeze23.vbparity.fformats.client.FfEquipment;
import com.coolfreeze23.vbparity.fformats.format.EquipmentInfo;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.LlamaModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.LlamaDecorLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.animal.horse.Llama;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** FIN-RENDER-14: llama carpets (and the trader llama's decor) draw their asset's native {@code llama_body} layers. */
@Mixin(LlamaDecorLayer.class)
public abstract class LlamaDecorLayerFfMixin {
    @WrapOperation(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/animal/horse/Llama;FFFFFF)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/model/LlamaModel;renderToBuffer(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;II)V"))
    private void vbp$nativeBody(LlamaModel<Llama> model, PoseStack pose, VertexConsumer consumer, int light, int overlay, Operation<Void> original,
                                @Local(argsOnly = true) MultiBufferSource buffers, @Local(argsOnly = true) Llama llama) {
        ResourceLocation trader = llama.isTraderLlama() ? ResourceLocation.withDefaultNamespace("trader_llama") : null;
        if (!FfEquipment.renderBody(model, llama.getBodyArmorItem(), trader, EquipmentInfo.LayerType.LLAMA_BODY, pose, buffers, light)) {
            original.call(model, pose, consumer, light, overlay);
        }
    }
}
