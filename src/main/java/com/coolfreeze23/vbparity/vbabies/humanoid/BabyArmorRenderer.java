package com.coolfreeze23.vbparity.vbabies.humanoid;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import org.jetbrains.annotations.Nullable;

/**
 * Native 26.2 HumanoidArmorLayer for babies: the baby armour model of the slot (animated like the body), the
 * {@code humanoid_baby} equipment texture for every slot (leggings included), no armour trim (EquipmentLayerRenderer
 * skips trims for HUMANOID_BABY), glint once.
 */
public final class BabyArmorRenderer {
    private static final List<EquipmentSlot> ORDER = List.of(EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.HEAD);
    private static final Map<ResourceLocation, ResourceLocation> TEXTURES = new HashMap<>();
    private static final Map<ResourceLocation, Boolean> PRESENT = new HashMap<>();

    private BabyArmorRenderer() {
    }

    /** {@code textures/models/armor/<asset>_layer_1<suffix>.png} to {@code textures/entity/equipment/humanoid_baby/<asset><suffix>.png}. */
    @Nullable
    static ResourceLocation babyTexture(ArmorMaterial.Layer layer) {
        ResourceLocation adult = layer.texture(false);
        ResourceLocation baby = TEXTURES.computeIfAbsent(adult, a -> {
            String path = a.getPath();
            String prefix = "textures/models/armor/";
            int at = path.lastIndexOf("_layer_1");
            if (!path.startsWith(prefix) || at < prefix.length() || !path.endsWith(".png")) {
                return a;
            }
            String asset = path.substring(prefix.length(), at);
            String suffix = path.substring(at + "_layer_1".length(), path.length() - 4);
            if (a.getNamespace().equals("minecraft") && asset.equals("turtle")) {
                asset = "turtle_scute";
            }
            return ResourceLocation.fromNamespaceAndPath(a.getNamespace(), "textures/entity/equipment/humanoid_baby/" + asset + suffix + ".png");
        });
        if (baby == adult) {
            return null;
        }
        // Native draws nothing for an equipment asset without humanoid_baby layers (other mods' armour).
        return PRESENT.computeIfAbsent(baby, b -> Minecraft.getInstance().getResourceManager().getResource(b).isPresent()) ? baby : null;
    }

    public static void clearCache() {
        PRESENT.clear();
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void render(HumanoidModel parent, NativeBabyHumanoid.BabyArmor armor, PoseStack poseStack, MultiBufferSource buffer, int light,
                              LivingEntity entity, float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks,
                              float netHeadYaw, float headPitch) {
        for (EquipmentSlot slot : ORDER) {
            ItemStack stack = entity.getItemBySlot(slot);
            if (!(stack.getItem() instanceof ArmorItem armorItem) || armorItem.getEquipmentSlot() != slot) {
                continue;
            }
            HumanoidModel model = armor.get(slot);
            parent.copyPropertiesTo(model);
            model.prepareMobModel(entity, limbSwing, limbSwingAmount, partialTick);
            model.setupAnim(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
            IClientItemExtensions extensions = IClientItemExtensions.of(stack);
            int fallbackColor = extensions.getDefaultDyeColor(stack);
            List<ArmorMaterial.Layer> layers = armorItem.getMaterial().value().layers();
            boolean foil = stack.hasFoil();
            for (int i = 0; i < layers.size(); i++) {
                ArmorMaterial.Layer layer = layers.get(i);
                int color = extensions.getArmorLayerTintColor(stack, entity, layer, i, fallbackColor);
                ResourceLocation texture = babyTexture(layer);
                if (color == 0 || texture == null) {
                    continue;
                }
                model.renderToBuffer(poseStack, buffer.getBuffer(RenderType.armorCutoutNoCull(texture)), light, OverlayTexture.NO_OVERLAY, color);
                if (foil) {
                    model.renderToBuffer(poseStack, buffer.getBuffer(RenderType.armorEntityGlint()), light, OverlayTexture.NO_OVERLAY);
                    foil = false;
                }
            }
        }
    }
}
