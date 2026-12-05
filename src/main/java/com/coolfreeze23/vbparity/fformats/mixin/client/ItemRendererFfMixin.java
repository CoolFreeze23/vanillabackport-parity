package com.coolfreeze23.vbparity.fformats.mixin.client;

import com.coolfreeze23.vbparity.fformats.client.FfItemModels;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * FIN-RENDER-14: a stack whose item definition ({@code assets/<ns>/items/<id>.json}) a resource pack supplies is
 * modelled and drawn by that definition, as natively; every other stack keeps the 1.21.1 path.
 */
@Mixin(ItemRenderer.class)
public abstract class ItemRendererFfMixin {
    @Inject(method = "getModel", at = @At("HEAD"), cancellable = true)
    private void vbp$definitionModel(ItemStack stack, Level level, LivingEntity entity, int seed, CallbackInfoReturnable<BakedModel> cir) {
        BakedModel model = FfItemModels.forStack(stack, level, entity, seed);
        if (model != null) {
            cir.setReturnValue(model);
        }
    }

    @Inject(method = "render(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemDisplayContext;ZLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;IILnet/minecraft/client/resources/model/BakedModel;)V",
        at = @At("HEAD"), cancellable = true)
    private void vbp$definitionRender(ItemStack stack, ItemDisplayContext context, boolean leftHand, PoseStack pose, MultiBufferSource buffers,
                                      int light, int overlay, BakedModel model, CallbackInfo ci) {
        if (FfItemModels.render((ItemRenderer) (Object) this, model, stack, context, leftHand, pose, buffers, light, overlay)) {
            ci.cancel();
        }
    }
}
