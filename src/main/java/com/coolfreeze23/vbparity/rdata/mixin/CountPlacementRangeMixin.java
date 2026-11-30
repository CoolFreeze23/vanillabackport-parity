package com.coolfreeze23.vbparity.rdata.mixin;

import net.minecraft.world.level.levelgen.placement.CountPlacement;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** DATA-F05: the {@code count} placement accepts native's range 0..4096 (1.21.1: 0..256). Only widens what loads. */
@Mixin(CountPlacement.class)
public abstract class CountPlacementRangeMixin {
    @ModifyArg(method = "<clinit>", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/util/valueproviders/IntProvider;codec(II)Lcom/mojang/serialization/Codec;"), index = 1)
    private static int vbp$nativeMax(int max) {
        return 4096;
    }
}
