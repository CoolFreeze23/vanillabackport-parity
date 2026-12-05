package com.coolfreeze23.vbparity.fformats.client;

import com.coolfreeze23.vbparity.fformats.format.EquipmentInfo;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.item.ItemStack;

/**
 * Native EquipmentLayerRenderer on the 1.21.1 armour layers. Humanoid armour keeps 1.21.1's loop (model hooks, trims,
 * glint) and is handed stand-in {@link ArmorMaterial.Layer}s, one per native layer, that the colour and texture hooks map
 * back to the native layer; the body layers of animals draw the native layers in place of their single texture.
 */
public final class FfEquipment {
    private static final ResourceLocation MARKER = ResourceLocation.fromNamespaceAndPath("vbparity", "fformats_equipment");

    private FfEquipment() {
    }

    public static EquipmentInfo.LayerType humanoidType(EquipmentSlot slot) {
        return slot == EquipmentSlot.LEGS ? EquipmentInfo.LayerType.HUMANOID_LEGGINGS : EquipmentInfo.LayerType.HUMANOID;
    }

    @Nullable
    private static List<EquipmentInfo.Layer> humanoid(LivingEntity entity, EquipmentSlot slot) {
        return EquipmentAssets.layers(entity.getItemBySlot(slot), humanoidType(slot));
    }

    /** ArmorMaterial.layers() in HumanoidArmorLayer.renderArmorPiece: stand-ins when the asset has native layers. */
    public static List<ArmorMaterial.Layer> armorLayers(List<ArmorMaterial.Layer> original, LivingEntity entity, EquipmentSlot slot) {
        List<EquipmentInfo.Layer> layers = humanoid(entity, slot);
        if (layers == null) {
            return original;
        }
        List<ArmorMaterial.Layer> out = new ArrayList<>(layers.size());
        for (int i = 0; i < layers.size(); i++) {
            out.add(new ArmorMaterial.Layer(MARKER, "_ff" + i, layers.get(i).dyeable().isPresent()));
        }
        return out;
    }

    /** The stand-in's native layer index (its suffix "_ffI"), read back from 1.21.1's texture path; -1 for a real layer. */
    private static int index(ArmorMaterial.Layer layer) {
        ResourceLocation texture = layer.texture(false);
        String prefix = "textures/models/armor/" + MARKER.getPath() + "_layer_1_ff";
        String path = texture.getPath();
        if (!MARKER.getNamespace().equals(texture.getNamespace()) || !path.startsWith(prefix) || !path.endsWith(".png")) {
            return -1;
        }
        try {
            return Integer.parseInt(path.substring(prefix.length(), path.length() - 4));
        } catch (RuntimeException e) {
            return -1;
        }
    }

    public static boolean isStandIn(ArmorMaterial.Layer layer) {
        return index(layer) >= 0;
    }

    /** The native layer colour (0 = not drawn); Integer.MIN_VALUE when the layer is not a stand-in. */
    public static int armorColor(ItemStack stack, LivingEntity entity, EquipmentSlot slot, ArmorMaterial.Layer layer) {
        int i = index(layer);
        List<EquipmentInfo.Layer> layers = i < 0 ? null : EquipmentAssets.layers(stack, humanoidType(slot));
        if (layers == null || i >= layers.size()) {
            return Integer.MIN_VALUE;
        }
        return layers.get(i).color(EquipmentAssets.dye(stack));
    }

    /** The native layer texture, or null when the layer is not a stand-in. */
    @Nullable
    public static ResourceLocation armorTexture(ItemStack stack, EquipmentSlot slot, ArmorMaterial.Layer layer) {
        int i = index(layer);
        EquipmentInfo.LayerType type = humanoidType(slot);
        List<EquipmentInfo.Layer> layers = i < 0 ? null : EquipmentAssets.layers(stack, type);
        if (layers == null || i >= layers.size()) {
            return null;
        }
        return layers.get(i).textureLocation(type);
    }

    /** The first native layer texture of the type (elytra wings, happy ghast harness), or null. */
    @Nullable
    public static ResourceLocation firstTexture(ItemStack stack, EquipmentInfo.LayerType type) {
        List<EquipmentInfo.Layer> layers = EquipmentAssets.layers(stack, type);
        return layers == null || layers.isEmpty() ? null : layers.get(0).textureLocation(type);
    }

    @Nullable
    public static ResourceLocation ghastTexture(ItemLike item) {
        return firstTexture(new ItemStack(item), EquipmentInfo.LayerType.HAPPY_GHAST_BODY);
    }

    /**
     * Draws the native layers of an animal body item with the given model; false when 1.21.1's texture stays. The
     * asset is the item's, or {@code fallbackAsset} when the item has none (trader llama).
     */
    public static boolean renderBody(EntityModel<?> model, ItemStack stack, @Nullable ResourceLocation fallbackAsset, EquipmentInfo.LayerType type,
                                     PoseStack pose, MultiBufferSource buffers, int light) {
        ResourceLocation asset = stack.isEmpty() ? null : EquipmentAssets.assetId(stack);
        List<EquipmentInfo.Layer> layers = EquipmentAssets.layers(asset != null ? asset : fallbackAsset, type);
        if (layers == null) {
            return false;
        }
        int dye = stack.isEmpty() ? 0 : EquipmentAssets.dye(stack);
        for (EquipmentInfo.Layer layer : layers) {
            int color = layer.color(dye);
            if (color != 0) {
                model.renderToBuffer(pose, buffers.getBuffer(RenderType.armorCutoutNoCull(layer.textureLocation(type))), light,
                    OverlayTexture.NO_OVERLAY, color);
            }
        }
        return true;
    }
}
