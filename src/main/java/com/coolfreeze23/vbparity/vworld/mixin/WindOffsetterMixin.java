package com.coolfreeze23.vbparity.vworld.mixin;

import com.coolfreeze23.vbparity.vworld.WindOffsetterAccess;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** WORLD-08: native WindOffsetter.offset clamps each axis to [-maxOffset, maxOffset] (-1 = not set, 1.21.1). */
@Mixin(targets = "net.minecraft.world.level.levelgen.feature.LargeDripstoneFeature$WindOffsetter")
public abstract class WindOffsetterMixin implements WindOffsetterAccess {
    @Unique
    private int vbp$maxOffset = -1;

    @Override
    public void vbp$setMaxOffset(int maxOffset) {
        this.vbp$maxOffset = maxOffset;
    }

    @Inject(method = "<init>(ILnet/minecraft/util/RandomSource;Lnet/minecraft/util/valueproviders/FloatProvider;)V", at = @At("RETURN"))
    private void vbp$takeMaxOffset(CallbackInfo ci) {
        Integer max = NEXT_MAX_OFFSET.get();
        if (max != null) {
            NEXT_MAX_OFFSET.remove();
            this.vbp$maxOffset = max;
        }
    }

    @ModifyExpressionValue(method = "offset", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/Mth;floor(D)I"))
    private int vbp$clamp(int value) {
        return this.vbp$maxOffset < 0 ? value : Mth.clamp(value, -this.vbp$maxOffset, this.vbp$maxOffset);
    }
}
