package com.coolfreeze23.vbparity.player.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * VP-ME04: when an effect's tick asks to end it (absorption at 0 hearts), the current game's tickServer returns false and
 * the entity removes it through the iterator. 1.21.1 called removeEffect while LivingEntity.tickEffects iterated, which
 * threw (and swallowed) a ConcurrentModificationException, so every later effect skipped that tick.
 */
@Mixin(MobEffectInstance.class)
public abstract class MobEffectInstanceExpiryMixin {
    @Inject(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;removeEffect(Lnet/minecraft/core/Holder;)Z"), cancellable = true)
    private void vbp$expireThroughIterator(LivingEntity entity, Runnable onExpiration, CallbackInfoReturnable<Boolean> cir) {
        if (ParityConfig.NATIVE_EFFECT_EXPIRY.get()) {
            cir.setReturnValue(false);
        }
    }
}
