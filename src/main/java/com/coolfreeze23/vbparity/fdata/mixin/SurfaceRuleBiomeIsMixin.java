package com.coolfreeze23.vbparity.fdata.mixin;

import com.coolfreeze23.vbparity.fdata.worldgen.SingleBiomeIs;
import net.minecraft.util.KeyDispatchDataCodec;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * FIN-WORLDGEN-03. The surface rule {@code biome} condition also reads a single biome id (native holder set). The
 * field is replaced before SurfaceRules.ConditionSource.bootstrap registers it.
 */
@Mixin(targets = "net.minecraft.world.level.levelgen.SurfaceRules$BiomeConditionSource")
public abstract class SurfaceRuleBiomeIsMixin {
    @Shadow
    @Final
    @Mutable
    static KeyDispatchDataCodec<Object> CODEC;

    @Inject(method = "<clinit>", at = @At("RETURN"))
    private static void vbp$singleBiome(CallbackInfo ci) {
        CODEC = KeyDispatchDataCodec.of(SingleBiomeIs.wrap(CODEC.codec()));
    }
}
