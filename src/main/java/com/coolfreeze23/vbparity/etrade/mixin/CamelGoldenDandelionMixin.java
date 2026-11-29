package com.coolfreeze23.vbparity.etrade.mixin;

import com.coolfreeze23.vbparity.etrade.golden.AgeLock;
import com.coolfreeze23.vbparity.etrade.golden.GoldenDandelion;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.camel.Camel;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Native Camel.mobInteract ends with {@code isBaby() && player.isHolding(GOLDEN_DANDELION) ? super.mobInteract(...) : CONSUME}. */
@Mixin(Camel.class)
public abstract class CamelGoldenDandelionMixin extends AbstractHorse {
    protected CamelGoldenDandelionMixin(EntityType<? extends AbstractHorse> type, Level level) {
        super(type, level);
    }

    @Inject(method = "mobInteract", cancellable = true,
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/InteractionResult;sidedSuccess(Z)Lnet/minecraft/world/InteractionResult;", ordinal = 1))
    private void vbp$goldenDandelionPassThrough(Player player, InteractionHand hand, CallbackInfoReturnable<InteractionResult> cir) {
        if (AgeLock.on() && this.isBaby() && player.isHolding(GoldenDandelion.item())) {
            cir.setReturnValue(super.mobInteract(player, hand));
        }
    }
}
