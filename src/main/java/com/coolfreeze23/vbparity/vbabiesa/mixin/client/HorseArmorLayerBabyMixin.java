package com.coolfreeze23.vbparity.vbabiesa.mixin.client;

import com.coolfreeze23.vbparity.vbabiesa.NativeBabiesA;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.HorseArmorLayer;
import net.minecraft.world.entity.animal.horse.Horse;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * CL-11: native HorseRenderer's body-armour SimpleEquipmentLayer has no baby model, so it draws nothing on a foal
 * (1.21.1 drew the adult armour mesh, scaled down).
 */
@Mixin(HorseArmorLayer.class)
public abstract class HorseArmorLayerBabyMixin {
    @Inject(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/animal/horse/Horse;FFFFFF)V",
        at = @At("HEAD"), cancellable = true)
    private void vbp$noFoalArmor(PoseStack poseStack, MultiBufferSource buffer, int packedLight, Horse horse, float limbSwing, float limbSwingAmount,
                                 float partialTicks, float ageInTicks, float netHeadYaw, float headPitch, CallbackInfo ci) {
        if (NativeBabiesA.on(horse)) {
            ci.cancel();
        }
    }
}
