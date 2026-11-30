package com.coolfreeze23.vbparity.vhand.mixin.client;

import com.coolfreeze23.vbparity.vhand.NativeHand;
import com.coolfreeze23.vbparity.vhand.ViewBob;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Native GameRenderer.bobView with the native walk distance and bob of the local player ({@link ViewBob}). */
@Mixin(GameRenderer.class)
public abstract class GameRendererViewBobMixin {
    @Shadow
    @Final
    Minecraft minecraft;

    @Inject(method = "bobView", at = @At("HEAD"), cancellable = true)
    private void vbp$nativeBob(PoseStack poseStack, float partialTicks, CallbackInfo ci) {
        if (!NativeHand.on() || !(this.minecraft.getCameraEntity() instanceof ViewBob state)) {
            return;
        }
        ci.cancel();
        float wda = state.vbp$walkDist() - state.vbp$walkDistO();
        float walk = -(state.vbp$walkDist() + wda * partialTicks);
        float bob = Mth.lerp(partialTicks, state.vbp$bobO(), state.vbp$bob());
        poseStack.translate(Mth.sin(walk * (float) Math.PI) * bob * 0.5F, -Math.abs(Mth.cos(walk * (float) Math.PI) * bob), 0.0F);
        poseStack.mulPose(Axis.ZP.rotationDegrees(Mth.sin(walk * (float) Math.PI) * bob * 3.0F));
        poseStack.mulPose(Axis.XP.rotationDegrees(Math.abs(Mth.cos(walk * (float) Math.PI - 0.2F) * bob) * 5.0F));
    }
}
