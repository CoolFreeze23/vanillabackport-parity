package com.coolfreeze23.vbparity.etrade.mixin;

import com.coolfreeze23.vbparity.etrade.golden.AgeLock;
import com.coolfreeze23.vbparity.etrade.golden.GoldenDandelion;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.horse.AbstractChestedHorse;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.animal.horse.Horse;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Native Horse/AbstractChestedHorse.mobInteract: a baby touched by a player holding a golden dandelion goes straight
 * to {@code super.mobInteract} (AbstractHorse, then the age lock) instead of being fed or made mad.
 */
@Mixin({Horse.class, AbstractChestedHorse.class})
public abstract class HorseGoldenDandelionMixin extends AbstractHorse {
    protected HorseGoldenDandelionMixin(EntityType<? extends AbstractHorse> type, Level level) {
        super(type, level);
    }

    @Inject(method = "mobInteract", at = @At("HEAD"), cancellable = true)
    private void vbp$goldenDandelionPassThrough(Player player, InteractionHand hand, CallbackInfoReturnable<InteractionResult> cir) {
        if (AgeLock.on() && this.isBaby() && player.isHolding(GoldenDandelion.item())) {
            cir.setReturnValue(super.mobInteract(player, hand));
        }
    }
}
