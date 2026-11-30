package com.coolfreeze23.vbparity.rdata.mixin;

import com.coolfreeze23.vbparity.rdata.EffectBatchAccess;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * DATA-A08: removing several effects at once ({@code removeAllEffects}: death, commands, cleared-effects consumables;
 * NeoForge {@code removeEffectsCuredBy}: milk, honey, totems) fires {@code effects_changed} once, after every effect is
 * gone, as native {@code onEffectsRemoved}. {@link ServerPlayerEffectsChangedMixin} drops the per-effect trigger while a
 * batch runs. Single removals and expiries keep one trigger each, as natively.
 */
@Mixin(LivingEntity.class)
public abstract class EffectsChangedBatchMixin implements EffectBatchAccess {
    @Unique
    private int vbp$effectBatch;

    @Override
    public int vbp$effectBatch() {
        return this.vbp$effectBatch;
    }

    @Inject(method = {"removeAllEffects", "removeEffectsCuredBy"}, at = @At("HEAD"))
    private void vbp$startBatch(CallbackInfoReturnable<Boolean> cir) {
        if ((Object) this instanceof ServerPlayer && ParityConfig.on(ParityConfig.NATIVE_EFFECTS_CHANGED_BATCH)) {
            this.vbp$effectBatch++;
        }
    }

    @Inject(method = {"removeAllEffects", "removeEffectsCuredBy"}, at = @At("RETURN"))
    private void vbp$endBatch(CallbackInfoReturnable<Boolean> cir) {
        if (this.vbp$effectBatch > 0) {
            this.vbp$effectBatch--;
            if (this.vbp$effectBatch == 0 && cir.getReturnValue() && (Object) this instanceof ServerPlayer player) {
                CriteriaTriggers.EFFECTS_CHANGED.trigger(player, null);
            }
        }
    }
}
