package com.coolfreeze23.vbparity.vbabies.humanoid.mixin;

import com.coolfreeze23.vbparity.vbabies.humanoid.BabyVillagerModel;
import com.coolfreeze23.vbparity.vbabies.humanoid.BabyZombieVillagerModel;
import com.coolfreeze23.vbparity.vbabies.humanoid.HumanoidBabies;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.layers.VillagerProfessionLayer;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * CL-11: native VillagerProfessionLayer draws a baby's biome overlay from {@code <path>/baby/<type>.png} (the hat data
 * still comes from the adult {@code type} files; professions are not drawn on babies, as in 1.21.1).
 */
@Mixin(VillagerProfessionLayer.class)
public abstract class VillagerProfessionLayerBabyMixin {
    @WrapOperation(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/LivingEntity;FFFFFF)V",
        at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/entity/layers/VillagerProfessionLayer;getResourceLocation(Ljava/lang/String;Lnet/minecraft/resources/ResourceLocation;)Lnet/minecraft/resources/ResourceLocation;",
            ordinal = 0))
    private ResourceLocation vbp$babyType(VillagerProfessionLayer<?, ?> layer, String folder, ResourceLocation key, Operation<ResourceLocation> original) {
        Object parent = ((RenderLayer<?, ?>) (Object) this).getParentModel();
        if ("type".equals(folder) && (parent instanceof BabyVillagerModel || parent instanceof BabyZombieVillagerModel) && HumanoidBabies.on()) {
            return original.call(layer, "baby", key);
        }
        return original.call(layer, folder, key);
    }
}
