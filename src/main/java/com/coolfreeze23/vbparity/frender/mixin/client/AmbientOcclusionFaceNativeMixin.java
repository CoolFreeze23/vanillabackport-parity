package com.coolfreeze23.vbparity.frender.mixin.client;

import com.coolfreeze23.vbparity.frender.FRender;
import com.coolfreeze23.vbparity.frender.client.NativeAmbientOcclusion;
import java.util.BitSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** FIN-RENDER-03: smooth lighting of a quad face is the current game's (NativeAmbientOcclusion) instead of NeoForge 1.21.1's. */
@Mixin(targets = "net.minecraft.client.renderer.block.ModelBlockRenderer$AmbientOcclusionFace")
public abstract class AmbientOcclusionFaceNativeMixin {
    @Shadow
    @Final
    float[] brightness;

    @Shadow
    @Final
    int[] lightmap;

    @Inject(
        method = "calculate(Lnet/minecraft/world/level/BlockAndTintGetter;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;[FLjava/util/BitSet;Z)V",
        at = @At("HEAD"), cancellable = true
    )
    private void vbp$nativeSmoothLighting(BlockAndTintGetter level, BlockState state, BlockPos pos, Direction direction, float[] shape, BitSet shapeFlags,
                                          boolean shade, CallbackInfo ci) {
        if (FRender.smoothLighting()) {
            NativeAmbientOcclusion.calculate(level, state, pos, direction, shape, shapeFlags, shade, this.brightness, this.lightmap);
            ci.cancel();
        }
    }
}
