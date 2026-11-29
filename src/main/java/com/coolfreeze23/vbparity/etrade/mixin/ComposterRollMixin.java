package com.coolfreeze23.vbparity.etrade.mixin;

import com.coolfreeze23.vbparity.etrade.NativeComposter;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.ComposterBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * ED-3: the composter roll as native for each item. 26.2 items keep {@code level.getRandom().nextDouble() < chance}
 * (as 26.2 and 1.21.1). The Wilderness Bound items roll as 26.3-pre-1 does: the compostable weighted list
 * {@code {1: n, 0: 100 - n}}, one {@code nextInt(100)} with the layer added when it is below n. The empty-composter
 * case adds a layer without a roll in all three versions.
 */
@Mixin(ComposterBlock.class)
public abstract class ComposterRollMixin {
    @WrapOperation(method = "addItem", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/RandomSource;nextDouble()D"))
    private static double vbp$nativeRoll(RandomSource random, Operation<Double> original, @Local(argsOnly = true) ItemStack stack) {
        int percent = NativeComposter.weightedPercent(stack);
        if (percent < 0) {
            return original.call(random);
        }
        // The caller adds a layer when the value is below the chance (0 < chance <= 1).
        return random.nextInt(100) < percent ? 0.0 : 1.0;
    }
}
