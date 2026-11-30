package com.coolfreeze23.vbparity.vbabiesa.mixin.client;

import com.coolfreeze23.vbparity.vbabiesa.NativeBabiesA;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.layers.HorseMarkingLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.animal.horse.Horse;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** CL-11: native HorseMarkingLayer draws a foal with the {@code horse_markings_*_baby.png} textures (on the baby model). */
@Mixin(HorseMarkingLayer.class)
public abstract class HorseMarkingLayerBabyMixin {
    @WrapOperation(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/animal/horse/Horse;FFFFFF)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/RenderType;entityTranslucent(Lnet/minecraft/resources/ResourceLocation;)Lnet/minecraft/client/renderer/RenderType;"))
    private RenderType vbp$babyMarkings(ResourceLocation texture, Operation<RenderType> original, @Local(argsOnly = true) Horse horse) {
        if (NativeBabiesA.on(horse)) {
            ResourceLocation baby = NativeBabiesA.babyMarkings(texture);
            if (baby != null) {
                return original.call(baby);
            }
        }
        return original.call(texture);
    }
}
