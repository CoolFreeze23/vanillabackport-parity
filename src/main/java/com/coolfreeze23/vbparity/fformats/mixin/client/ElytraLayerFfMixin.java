package com.coolfreeze23.vbparity.fformats.mixin.client;

import com.coolfreeze23.vbparity.fformats.client.FfEquipment;
import com.coolfreeze23.vbparity.fformats.format.EquipmentInfo;
import net.minecraft.client.renderer.entity.layers.ElytraLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** FIN-RENDER-14: the elytra texture (when no player skin elytra or cape is drawn) from the asset's native wings layer. */
@Mixin(ElytraLayer.class)
public abstract class ElytraLayerFfMixin {
    @Inject(method = "getElytraTexture", at = @At("HEAD"), cancellable = true, remap = false)
    private void vbp$nativeWings(ItemStack stack, LivingEntity entity, CallbackInfoReturnable<ResourceLocation> cir) {
        ResourceLocation texture = FfEquipment.firstTexture(stack, EquipmentInfo.LayerType.WINGS);
        if (texture != null) {
            cir.setReturnValue(texture);
        }
    }
}
