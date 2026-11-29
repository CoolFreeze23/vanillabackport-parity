package com.coolfreeze23.vbparity.player.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.enchantment.LevelBasedValue;
import net.minecraft.world.item.enchantment.effects.RemoveBinomial;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * VP-EN06: the current game's RemoveBinomial (Unbreaking) uses one Gaussian draw, {@code round(floor(n p) + g sqrt(n p (1-p)))}
 * clamped to [0, n], when n > 128 and both n p and n (1 - p) are at least 20; otherwise the same per-point loop.
 */
@Mixin(RemoveBinomial.class)
public abstract class RemoveBinomialMixin {
    @Shadow
    @Final
    private LevelBasedValue chance;

    @Inject(method = "process", at = @At("HEAD"), cancellable = true)
    private void vbp$normalApproximation(int enchantmentLevel, RandomSource random, float value, CallbackInfoReturnable<Float> cir) {
        if (!ParityConfig.NATIVE_UNBREAKING_APPROX.get()) {
            return;
        }
        float p = this.chance.calculate(enchantmentLevel);
        if (value > 128.0F && value * p >= 20.0F && value * (1.0F - p) >= 20.0F) {
            double mean = Math.floor(value * p);
            double sigma = Math.sqrt(value * p * (1.0F - p));
            int drop = (int) Math.round(mean + random.nextGaussian() * sigma);
            drop = Mth.clamp(drop, 0, (int) value);
            cir.setReturnValue(value - drop);
        }
    }
}
