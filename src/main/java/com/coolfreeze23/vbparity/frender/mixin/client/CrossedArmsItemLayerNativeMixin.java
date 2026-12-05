package com.coolfreeze23.vbparity.frender.mixin.client;

import com.coolfreeze23.vbparity.frender.FRender;
import com.coolfreeze23.vbparity.frender.client.NativeCrossedArms;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.layers.CrossedArmsItemLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** FIN-RENDER-09: adult villagers, wandering traders and witches hold their item at the native crossed-arms position. */
@Mixin(CrossedArmsItemLayer.class)
public abstract class CrossedArmsItemLayerNativeMixin {
    @WrapOperation(
        method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/LivingEntity;FFFFFF)V",
        at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;translate(FFF)V")
    )
    private void vbp$nativeArms(PoseStack poseStack, float x, float y, float z, Operation<Void> original,
                                @Local(argsOnly = true) LivingEntity entity) {
        if (FRender.crossedArmsItem() && NativeCrossedArms.applies(entity)) {
            NativeCrossedArms.apply(poseStack, ((RenderLayer<?, ?>) (Object) this).getParentModel());
        } else {
            original.call(poseStack, x, y, z);
        }
    }
}
