package com.coolfreeze23.vbparity.vclient.mixin.client;

import com.coolfreeze23.vbparity.vclient.NativeFog;
import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.shaders.Uniform;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.ShaderInstance;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** CL-05: uploads the second native fog ramp to the shaders of the native_fog pack (absent elsewhere: nothing happens). */
@Mixin(ShaderInstance.class)
public abstract class ShaderInstanceFogMixin {
    @Unique
    private boolean vbp$fogLooked;
    @Unique
    private Uniform vbp$extraStart;
    @Unique
    private Uniform vbp$extraEnd;
    @Unique
    private Uniform vbp$extraShape;

    @Shadow
    public abstract Uniform getUniform(String name);

    @Inject(method = "setDefaultUniforms", at = @At("TAIL"))
    private void vbp$extraFog(VertexFormat.Mode mode, Matrix4f frustumMatrix, Matrix4f projectionMatrix, Window window, CallbackInfo ci) {
        if (!this.vbp$fogLooked) {
            this.vbp$fogLooked = true;
            this.vbp$extraStart = this.getUniform("FogExtraStart");
            this.vbp$extraEnd = this.getUniform("FogExtraEnd");
            this.vbp$extraShape = this.getUniform("FogExtraShape");
        }
        if (this.vbp$extraStart != null) {
            this.vbp$extraStart.set(NativeFog.extraStart);
        }
        if (this.vbp$extraEnd != null) {
            this.vbp$extraEnd.set(NativeFog.extraEnd);
        }
        if (this.vbp$extraShape != null) {
            this.vbp$extraShape.set(NativeFog.extraShape);
        }
    }
}
