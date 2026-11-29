package com.coolfreeze23.vbparity.rng.mixin.client;

import com.coolfreeze23.vbparity.rng.client.RngClient;
import net.minecraft.client.renderer.entity.UndeadHorseRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Zombie horse foal: horse_zombie_baby.png, also when VB's own zombie horse texture swap is not active. */
@Mixin(UndeadHorseRenderer.class)
public abstract class UndeadHorseFoalTextureMixin {
    @Inject(method = "getTextureLocation(Lnet/minecraft/world/entity/animal/horse/AbstractHorse;)Lnet/minecraft/resources/ResourceLocation;", at = @At("HEAD"), cancellable = true)
    private void vbp$foalTexture(AbstractHorse entity, CallbackInfoReturnable<ResourceLocation> cir) {
        if (entity.isBaby() && entity.getType() == EntityType.ZOMBIE_HORSE) {
            cir.setReturnValue(RngClient.ZOMBIE_HORSE_BABY_TEXTURE);
        }
    }
}
