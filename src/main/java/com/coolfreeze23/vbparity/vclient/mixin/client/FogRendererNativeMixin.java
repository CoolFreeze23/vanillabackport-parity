package com.coolfreeze23.vbparity.vclient.mixin.client;

import com.coolfreeze23.vbparity.vclient.NativeFog;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.FogRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** CL-05/CL-07: native fog distances after the 1.21.1 (and NeoForge event) fog setup. See {@link NativeFog}. */
@Mixin(FogRenderer.class)
public abstract class FogRendererNativeMixin {
    @Inject(method = "setupFog", at = @At("TAIL"))
    private static void vbp$nativeFog(Camera camera, FogRenderer.FogMode fogMode, float farPlaneDistance, boolean shouldCreateFog,
                                      float partialTick, CallbackInfo ci) {
        NativeFog.setupFog(camera, fogMode, farPlaneDistance, shouldCreateFog, partialTick);
    }

    @Inject(method = "setupNoFog", at = @At("TAIL"))
    private static void vbp$noFog(CallbackInfo ci) {
        NativeFog.clearExtra();
    }
}
