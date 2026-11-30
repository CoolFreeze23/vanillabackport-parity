package com.coolfreeze23.vbparity.vbabies.humanoid.mixin;

import com.coolfreeze23.vbparity.vbabies.humanoid.HumanoidBabies;
import com.coolfreeze23.vbparity.vbabies.humanoid.NativeBabyHumanoid;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.renderer.entity.layers.CustomHeadLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** CL-11: native CustomHeadLayer has no baby shrink (0.7 scale); heads and skulls sit full size on the native baby head. */
@Mixin(CustomHeadLayer.class)
public abstract class CustomHeadLayerBabyMixin {
    @WrapOperation(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/LivingEntity;FFFFFF)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;isBaby()Z"))
    private boolean vbp$noBabyShrink(LivingEntity entity, Operation<Boolean> original) {
        if (((RenderLayer<?, ?>) (Object) this).getParentModel() instanceof NativeBabyHumanoid && HumanoidBabies.on()) {
            return false;
        }
        return original.call(entity);
    }
}
