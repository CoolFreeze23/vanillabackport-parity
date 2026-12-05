package com.coolfreeze23.vbparity.fformats.mixin.client;

import com.coolfreeze23.vbparity.fformats.client.FfEquipment;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import java.util.List;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.ClientHooks;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * FIN-RENDER-14: armour whose equipment asset ({@code equipment/<asset>.json}, or the current game's own) has
 * {@code humanoid} / {@code humanoid_leggings} layers with textures in the loaded packs draws those layers, colours and
 * textures natively; trims, glint and armour model hooks stay 1.21.1's.
 */
@Mixin(HumanoidArmorLayer.class)
public abstract class HumanoidArmorLayerFfMixin {
    private static final String PIECE = "renderArmorPiece(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;"
        + "Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/entity/EquipmentSlot;ILnet/minecraft/client/model/HumanoidModel;FFFFFF)V";

    @WrapOperation(method = PIECE,
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ArmorMaterial;layers()Ljava/util/List;"))
    private List<ArmorMaterial.Layer> vbp$nativeLayers(ArmorMaterial material, Operation<List<ArmorMaterial.Layer>> original,
                                                       @Local(argsOnly = true) LivingEntity entity, @Local(argsOnly = true) EquipmentSlot slot) {
        return FfEquipment.armorLayers(original.call(material), entity, slot);
    }

    @WrapOperation(method = PIECE,
        at = @At(value = "INVOKE", target = "Lnet/neoforged/neoforge/client/extensions/common/IClientItemExtensions;getArmorLayerTintColor(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ArmorMaterial$Layer;II)I"))
    private int vbp$nativeColor(IClientItemExtensions extensions, ItemStack stack, LivingEntity entity, ArmorMaterial.Layer layer, int index,
                                int defaultColor, Operation<Integer> original, @Local(argsOnly = true) EquipmentSlot slot) {
        int color = FfEquipment.armorColor(stack, entity, slot, layer);
        return color != Integer.MIN_VALUE ? color : original.call(extensions, stack, entity, layer, index, defaultColor);
    }

    @WrapOperation(method = PIECE,
        at = @At(value = "INVOKE", target = "Lnet/neoforged/neoforge/client/ClientHooks;getArmorTexture(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ArmorMaterial$Layer;ZLnet/minecraft/world/entity/EquipmentSlot;)Lnet/minecraft/resources/ResourceLocation;"))
    private ResourceLocation vbp$nativeTexture(Entity entity, ItemStack stack, ArmorMaterial.Layer layer, boolean inner, EquipmentSlot slot,
                                               Operation<ResourceLocation> original) {
        ResourceLocation texture = FfEquipment.armorTexture(stack, slot, layer);
        return texture != null ? texture : original.call(entity, stack, layer, inner, slot);
    }
}
