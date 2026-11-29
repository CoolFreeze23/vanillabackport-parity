package com.coolfreeze23.vbparity.vworld.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.vworld.WindOffsetterAccess;
import com.coolfreeze23.vbparity.vworld.WorldSwitches;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.level.levelgen.feature.LargeDripstoneFeature;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.LargeDripstoneConfiguration;

/** WORLD-08: native new WindOffsetter(originY, random, windSpeed, 16 - radius): the lean is clamped to 16 minus the radius. */
@Mixin(LargeDripstoneFeature.class)
public abstract class LargeDripstoneFeatureMixin {
    /** Right before the wind is built: hand the native limit to the WindOffsetter constructor (WindOffsetterMixin). */
    @Inject(method = "place", at = @At(value = "NEW",
        target = "(ILnet/minecraft/util/RandomSource;Lnet/minecraft/util/valueproviders/FloatProvider;)Lnet/minecraft/world/level/levelgen/feature/LargeDripstoneFeature$WindOffsetter;"))
    private void vbp$maxOffset(FeaturePlaceContext<LargeDripstoneConfiguration> context, CallbackInfoReturnable<Boolean> cir, @Local(ordinal = 2) int radius) {
        if (WorldSwitches.on(ParityConfig.NATIVE_LARGE_DRIPSTONE)) {
            WindOffsetterAccess.NEXT_MAX_OFFSET.set(16 - radius);
        }
    }
}
