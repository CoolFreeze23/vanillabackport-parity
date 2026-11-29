package com.coolfreeze23.vbparity.rng.mixin.client;

import com.blackgear.vanillabackport.client.api.modules.mob_rendering.ZombieHorseRenderer;
import com.coolfreeze23.vbparity.rng.client.RngClient;
import java.util.Optional;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Zombie horse foal: native UndeadHorseRenderer uses horse_zombie_baby.png for babies (with BabyHorseModel). */
@Mixin(value = ZombieHorseRenderer.class, remap = false)
public abstract class ZombieHorseFoalTextureMixin {
    @Inject(method = "getTexture(Lnet/minecraft/world/entity/animal/horse/AbstractHorse;)Ljava/util/Optional;", at = @At("HEAD"), cancellable = true)
    private void vbp$foalTexture(AbstractHorse entity, CallbackInfoReturnable<Optional<?>> cir) {
        if (entity.isBaby() && entity.getType() == EntityType.ZOMBIE_HORSE) {
            cir.setReturnValue(Optional.of(RngClient.ZOMBIE_HORSE_BABY_TEXTURE));
        }
    }
}
