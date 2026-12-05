package com.coolfreeze23.vbparity.fformats.mixin.client;

import com.coolfreeze23.vbparity.fformats.client.FfEquipment;
import com.coolfreeze23.vbparity.fformats.format.EquipmentInfo;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.HorseModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.HorseArmorLayer;
import net.minecraft.world.entity.animal.horse.Horse;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** FIN-RENDER-14: horse armour draws its asset's native {@code horse_body} layers. */
@Mixin(HorseArmorLayer.class)
public abstract class HorseArmorLayerFfMixin {
    @WrapOperation(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/animal/horse/Horse;FFFFFF)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/model/HorseModel;renderToBuffer(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;III)V"))
    private void vbp$nativeBody(HorseModel<Horse> model, PoseStack pose, VertexConsumer consumer, int light, int overlay, int color,
                                Operation<Void> original, @Local(argsOnly = true) MultiBufferSource buffers, @Local(argsOnly = true) Horse horse) {
        if (!FfEquipment.renderBody(model, horse.getBodyArmorItem(), null, EquipmentInfo.LayerType.HORSE_BODY, pose, buffers, light)) {
            original.call(model, pose, consumer, light, overlay, color);
        }
    }
}
