package com.coolfreeze23.vbparity.fformats.mixin.client;

import com.blackgear.vanillabackport.client.level.layer.GhastEquipmentManager;
import com.coolfreeze23.vbparity.fformats.client.FfEquipment;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ItemLike;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** FIN-RENDER-14: the happy ghast harness texture from the asset's native {@code happy_ghast_body} layer. */
@Mixin(value = GhastEquipmentManager.class, remap = false)
public abstract class GhastEquipmentManagerFfMixin {
    @Inject(method = "getTexture", at = @At("HEAD"), cancellable = true)
    private static void vbp$nativeHarness(ItemLike item, CallbackInfoReturnable<ResourceLocation> cir) {
        ResourceLocation texture = FfEquipment.ghastTexture(item);
        if (texture != null) {
            cir.setReturnValue(texture);
        }
    }
}
