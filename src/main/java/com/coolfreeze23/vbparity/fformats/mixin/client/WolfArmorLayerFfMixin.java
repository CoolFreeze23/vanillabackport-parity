package com.coolfreeze23.vbparity.fformats.mixin.client;

import com.coolfreeze23.vbparity.fformats.client.EquipmentAssets;
import com.coolfreeze23.vbparity.fformats.client.FfEquipment;
import com.coolfreeze23.vbparity.fformats.format.EquipmentInfo;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.WolfModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.WolfArmorLayer;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.item.AnimalArmorItem;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** FIN-RENDER-14: wolf armour draws its asset's native {@code wolf_body} layers (the cracks stay 1.21.1's). */
@Mixin(WolfArmorLayer.class)
public abstract class WolfArmorLayerFfMixin {
    private static final String RENDER = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/animal/Wolf;FFFFFF)V";

    @WrapOperation(method = RENDER,
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/model/WolfModel;renderToBuffer(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;II)V"))
    private void vbp$nativeBody(WolfModel<Wolf> model, PoseStack pose, VertexConsumer consumer, int light, int overlay, Operation<Void> original,
                                @Local(argsOnly = true) MultiBufferSource buffers, @Local(argsOnly = true) Wolf wolf) {
        if (!FfEquipment.renderBody(model, wolf.getBodyArmorItem(), null, EquipmentInfo.LayerType.WOLF_BODY, pose, buffers, light)) {
            original.call(model, pose, consumer, light, overlay);
        }
    }

    @WrapOperation(method = RENDER,
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/entity/layers/WolfArmorLayer;maybeRenderColoredLayer(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/AnimalArmorItem;)V"))
    private void vbp$nativeDyedLayer(WolfArmorLayer layer, PoseStack pose, MultiBufferSource buffers, int light, ItemStack stack, AnimalArmorItem item,
                                     Operation<Void> original) {
        // the native layers above already include the dyed overlay
        if (EquipmentAssets.layers(stack, EquipmentInfo.LayerType.WOLF_BODY) == null) {
            original.call(layer, pose, buffers, light, stack, item);
        }
    }
}
