package com.coolfreeze23.vbparity.vbabies.humanoid.mixin;

import com.coolfreeze23.vbparity.vbabies.humanoid.BabyDrownedModel;
import com.coolfreeze23.vbparity.vbabies.humanoid.HumanoidBabies;
import com.coolfreeze23.vbparity.vbabies.humanoid.HumanoidBabyLayers;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.DrownedOuterLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** CL-11: native DrownedOuterLayer for babies: the baby outer mesh (drowned_baby#outer) with drowned_outer_layer_baby.png. */
@Mixin(DrownedOuterLayer.class)
public abstract class DrownedOuterLayerBabyMixin {
    @Unique
    private static final ResourceLocation VBP_BABY_OUTER = ResourceLocation.withDefaultNamespace("textures/entity/zombie/drowned_outer_layer_baby.png");
    @Unique
    private BabyDrownedModel vbp$babyOuter;

    @Inject(method = "<init>", at = @At("TAIL"))
    private void vbp$bakeBabyOuter(RenderLayerParent<?, ?> renderer, EntityModelSet modelSet, CallbackInfo ci) {
        this.vbp$babyOuter = new BabyDrownedModel(modelSet.bakeLayer(HumanoidBabyLayers.DROWNED_OUTER));
    }

    @Unique
    private boolean vbp$baby() {
        return ((RenderLayer<?, ?>) (Object) this).getParentModel() instanceof BabyDrownedModel && this.vbp$babyOuter != null && HumanoidBabies.on();
    }

    @ModifyArg(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/monster/Drowned;FFFFFF)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/entity/layers/DrownedOuterLayer;coloredCutoutModelCopyLayerRender(Lnet/minecraft/client/model/EntityModel;Lnet/minecraft/client/model/EntityModel;Lnet/minecraft/resources/ResourceLocation;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/LivingEntity;FFFFFFI)V"),
        index = 1)
    private EntityModel<?> vbp$babyModel(EntityModel<?> model) {
        return this.vbp$baby() ? this.vbp$babyOuter : model;
    }

    @ModifyArg(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/monster/Drowned;FFFFFF)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/entity/layers/DrownedOuterLayer;coloredCutoutModelCopyLayerRender(Lnet/minecraft/client/model/EntityModel;Lnet/minecraft/client/model/EntityModel;Lnet/minecraft/resources/ResourceLocation;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/LivingEntity;FFFFFFI)V"),
        index = 2)
    private ResourceLocation vbp$babyTexture(ResourceLocation texture) {
        return this.vbp$baby() ? VBP_BABY_OUTER : texture;
    }
}
