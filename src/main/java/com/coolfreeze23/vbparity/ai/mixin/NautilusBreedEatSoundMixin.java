package com.coolfreeze23.vbparity.ai.mixin;

import com.blackgear.vanillabackport.common.level.entities.mob.animal.nautilus.AbstractNautilus;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** AI-MNT-D1: native Animal.mobInteract plays the eating sound after feeding to breed and after feeding a baby. */
@Mixin(Animal.class)
public abstract class NautilusBreedEatSoundMixin {
    @Inject(
        method = "mobInteract",
        at = {
            @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/animal/Animal;setInLove(Lnet/minecraft/world/entity/player/Player;)V", shift = At.Shift.AFTER),
            @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/animal/Animal;ageUp(IZ)V", shift = At.Shift.AFTER)
        }
    )
    private void vbp$nautilusEatSound(Player player, InteractionHand hand, CallbackInfoReturnable<InteractionResult> cir) {
        if ((Object) this instanceof AbstractNautilus nautilus) {
            ((AbstractNautilusInvoker) nautilus).vbp$playEatingSound();
        } else if (com.coolfreeze23.vbparity.shared.ParityConfig.on(com.coolfreeze23.vbparity.shared.ParityConfig.NATIVE_FEEDING_EAT_SOUND)) {
            // RES-ENT-M01: the native playEatingSound overrides of the frog, goat and sniffer (goat and sniffer play it
            // again from their own mobInteract, as natively)
            Object self = this;
            if (self instanceof net.minecraft.world.entity.animal.frog.Frog frog) {
                frog.level().playSound(null, frog, net.minecraft.sounds.SoundEvents.FROG_EAT, net.minecraft.sounds.SoundSource.NEUTRAL, 2.0F, 1.0F);
            } else if (self instanceof net.minecraft.world.entity.animal.goat.Goat goat) {
                goat.level().playSound(null, goat, goat.isScreamingGoat() ? net.minecraft.sounds.SoundEvents.GOAT_SCREAMING_EAT : net.minecraft.sounds.SoundEvents.GOAT_EAT,
                    net.minecraft.sounds.SoundSource.NEUTRAL, 1.0F, net.minecraft.util.Mth.randomBetween(goat.level().getRandom(), 0.8F, 1.2F));
            } else if (self instanceof net.minecraft.world.entity.animal.sniffer.Sniffer sniffer) {
                sniffer.level().playSound(null, sniffer, net.minecraft.sounds.SoundEvents.SNIFFER_EAT, net.minecraft.sounds.SoundSource.NEUTRAL, 1.0F,
                    net.minecraft.util.Mth.randomBetween(sniffer.level().getRandom(), 0.8F, 1.2F));
            }
        }
    }
}
