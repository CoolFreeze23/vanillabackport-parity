package com.coolfreeze23.vbparity.etrade.mixin;

import com.coolfreeze23.vbparity.etrade.golden.AgeLock;
import com.coolfreeze23.vbparity.etrade.golden.GoldenDandelion;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Panda;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Native Panda.mobInteract: bamboo grows a baby only {@code if (canAgeUp())}, a locked baby returns PASS, and a baby
 * touched with a golden dandelion goes to {@code super.mobInteract} (the age lock) instead of PASS.
 */
@Mixin(Panda.class)
public abstract class PandaAgeLockMixin extends Animal {
    protected PandaAgeLockMixin(EntityType<? extends Animal> type, Level level) {
        super(type, level);
    }

    @Inject(method = "mobInteract", cancellable = true, at = @At(value = "INVOKE", target = "isBaby()Z", ordinal = 0))
    private void vbp$lockedBabyPasses(Player player, InteractionHand hand, CallbackInfoReturnable<InteractionResult> cir) {
        if (AgeLock.on() && this.isBaby() && !AgeLock.canAgeUp(this)) {
            cir.setReturnValue(InteractionResult.PASS);
        }
    }

    /** The non-food branch: native {@code isBaby() && player.isHolding(GOLDEN_DANDELION) ? super.mobInteract(...) : PASS}. */
    @Inject(method = "mobInteract", cancellable = true, at = @At("HEAD"))
    private void vbp$goldenDandelionPassThrough(Player player, InteractionHand hand, CallbackInfoReturnable<InteractionResult> cir) {
        Panda self = (Panda) (Object) this;
        if (AgeLock.on() && !self.isScared() && !self.isOnBack() && !this.isFood(player.getItemInHand(hand)) && this.isBaby()
            && player.isHolding(GoldenDandelion.item())) {
            cir.setReturnValue(super.mobInteract(player, hand));
        }
    }
}
