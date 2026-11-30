package com.coolfreeze23.vbparity.sweep.env.mixin.client;

import com.coolfreeze23.vbparity.sweep.env.EnvAttributes;
import com.coolfreeze23.vbparity.sweep.env.NArgb;
import com.coolfreeze23.vbparity.sweep.env.NMoonPhase;
import com.coolfreeze23.vbparity.sweep.env.client.EnvClient;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.math.Axis;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.client.renderer.LevelRenderer;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

/**
 * Native 26.2 {@code SkyRenderer} values in the 1.21.1 sky: sun angle ({@code visual/sun_angle}) for the sun, moon and
 * star rotation and the sunrise side, moon and star angles of their own (applied as an extra rotation relative to the
 * sun), the moon phase ({@code visual/moon_phase}), the sunrise/sunset fan colour ({@code visual/sunrise_sunset_color},
 * none when its alpha is 0) and the star brightness ({@code visual/star_brightness}, which carries the weather itself, so
 * 1.21.1's extra rain factor is dropped). The sky colour comes from {@code ClientLevelEnvMixin}. Every hook falls back to
 * 1.21.1 when the attribute system does not run for the level. Client only, not tested in a client.
 */
@Mixin(LevelRenderer.class)
public abstract class LevelRendererSkyEnvMixin {
    @Shadow
    @Nullable
    private ClientLevel level;

    @WrapOperation(method = "renderSky", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/DimensionSpecialEffects;getSunriseColor(FF)[F"))
    private float[] vbparity$sunriseColor(DimensionSpecialEffects effects, float timeOfDay, float partialTicks, Operation<float[]> original) {
        Integer color = EnvClient.probe(this.level, EnvAttributes.SUNRISE_SUNSET_COLOR, partialTicks);
        if (color == null) {
            return original.call(effects, timeOfDay, partialTicks);
        }
        float alpha = NArgb.alphaFloat(color);
        return alpha <= 0.0F ? null : new float[] {NArgb.redFloat(color), NArgb.greenFloat(color), NArgb.blueFloat(color), alpha};
    }

    @WrapOperation(method = "renderSky", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/ClientLevel;getSunAngle(F)F"))
    private float vbparity$sunAngle(ClientLevel level, float partialTicks, Operation<Float> original) {
        Float angle = EnvClient.probe(level, EnvAttributes.SUN_ANGLE, partialTicks);
        return angle == null ? original.call(level, partialTicks) : angle * (float) (Math.PI / 180.0);
    }

    /** The second getTimeOfDay is the sun/moon/star rotation, timeOfDay * 360 degrees. */
    @WrapOperation(method = "renderSky", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/ClientLevel;getTimeOfDay(F)F", ordinal = 1))
    private float vbparity$sunRotation(ClientLevel level, float partialTicks, Operation<Float> original) {
        Float angle = EnvClient.probe(level, EnvAttributes.SUN_ANGLE, partialTicks);
        return angle == null ? original.call(level, partialTicks) : angle / 360.0F;
    }

    @ModifyExpressionValue(method = "renderSky", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/ClientLevel;getMoonPhase()I"))
    private int vbparity$moonPhase(int phase) {
        NMoonPhase moon = EnvClient.probe(this.level, EnvAttributes.MOON_PHASE, 1.0F);
        return moon == null ? phase : moon.index();
    }

    /** The moon quad (vertices 6..9) is drawn in the sun's rotation at y = -100; native rotates it by its own angle. */
    @ModifyArg(method = "renderSky", index = 0, slice = @org.spongepowered.asm.mixin.injection.Slice(
            from = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/ClientLevel;getMoonPhase()I")),
            at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/BufferBuilder;addVertex(Lorg/joml/Matrix4f;FFF)Lcom/mojang/blaze3d/vertex/VertexConsumer;"))
    private Matrix4f vbparity$moonRotation(Matrix4f pose) {
        return this.vbparity$relative(pose, EnvAttributes.MOON_ANGLE, 180.0F);
    }

    @ModifyArg(method = "renderSky", index = 0, at = @At(value = "INVOKE", ordinal = 1,
            target = "Lcom/mojang/blaze3d/vertex/VertexBuffer;drawWithShader(Lorg/joml/Matrix4f;Lorg/joml/Matrix4f;Lnet/minecraft/client/renderer/ShaderInstance;)V"))
    private Matrix4f vbparity$starRotation(Matrix4f pose) {
        return this.vbparity$relative(pose, EnvAttributes.STAR_ANGLE, 0.0F);
    }

    /** Native star brightness already includes the weather; 1.21.1 multiplies it by (1 - rain) once more. */
    @ModifyArgs(method = "renderSky", at = @At(value = "INVOKE", ordinal = 3, target = "Lcom/mojang/blaze3d/systems/RenderSystem;setShaderColor(FFFF)V"))
    private void vbparity$starBrightness(Args args) {
        Float brightness = EnvClient.probe(this.level, EnvAttributes.STAR_BRIGHTNESS, vbparity$partialTick());
        if (brightness != null) {
            args.set(0, brightness);
            args.set(1, brightness);
            args.set(2, brightness);
            args.set(3, brightness);
        }
    }

    @WrapOperation(method = "renderSky", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/ClientLevel;getStarBrightness(F)F"))
    private float vbparity$starGate(ClientLevel level, float partialTicks, Operation<Float> original) {
        Float brightness = EnvClient.probe(level, EnvAttributes.STAR_BRIGHTNESS, partialTicks);
        return brightness == null ? original.call(level, partialTicks) : brightness;
    }

    private Matrix4f vbparity$relative(Matrix4f pose, com.coolfreeze23.vbparity.sweep.env.EnvAttribute<Float> attribute, float offsetFromSun) {
        float pt = vbparity$partialTick();
        Float own = EnvClient.probe(this.level, attribute, pt);
        Float sun = EnvClient.probe(this.level, EnvAttributes.SUN_ANGLE, pt);
        if (own == null || sun == null) {
            return pose;
        }
        float delta = own - sun - offsetFromSun;
        if (delta == 0.0F || delta % 360.0F == 0.0F) {
            return pose;
        }
        return new Matrix4f(pose).rotate(Axis.XP.rotationDegrees(delta));
    }

    private static float vbparity$partialTick() {
        return net.minecraft.client.Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false);
    }
}
