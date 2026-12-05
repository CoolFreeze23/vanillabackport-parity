package com.coolfreeze23.vbparity.fdata.mixin;

import com.coolfreeze23.vbparity.fdata.worldgen.PreliminarySurfaceLevel;
import net.minecraft.server.level.ColumnPos;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.NoiseChunk;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** FIN-WORLDGEN-03. A router in the current game's format gives the preliminary surface height directly (native NoiseChunk). */
@Mixin(NoiseChunk.class)
public abstract class NoiseChunkPreliminarySurfaceMixin {
    @Shadow
    @Final
    private DensityFunction initialDensityNoJaggedness;

    @Inject(method = "computePreliminarySurfaceLevel", at = @At("HEAD"), cancellable = true)
    private void vbp$nativeSurface(long packedPos, CallbackInfoReturnable<Integer> cir) {
        if (this.initialDensityNoJaggedness instanceof PreliminarySurfaceLevel level) {
            cir.setReturnValue(level.surfaceAt(ColumnPos.getX(packedPos), ColumnPos.getZ(packedPos)));
        }
    }
}
