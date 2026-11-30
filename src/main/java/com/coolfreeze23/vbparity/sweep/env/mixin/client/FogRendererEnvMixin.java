package com.coolfreeze23.vbparity.sweep.env.mixin.client;

import com.coolfreeze23.vbparity.sweep.env.EnvAttributes;
import com.coolfreeze23.vbparity.sweep.env.NArgb;
import com.coolfreeze23.vbparity.sweep.env.client.EnvClient;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.shaders.FogShape;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.material.FogType;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Native 26.2 fog base colours ({@code AtmosphericFogEnvironment.getBaseColor} and {@code WaterFogEnvironment}) in the
 * 1.21.1 fog pipeline. The base colour replaces 1.21.1's (biome fog sample, sunrise mix, sky mix, rain and thunder
 * darkening) right before the void darkness step, which, with boss darkening and night vision, stays 1.21.1's (they match
 * native's). Water fog distances are {@code visual/water_fog_start_distance} and {@code water_fog_end_distance} (the biome
 * x0.85 is now a biome attribute) times the water vision. Client only, not tested in a client.
 */
@Mixin(FogRenderer.class)
public abstract class FogRendererEnvMixin {
    @Shadow
    private static float fogRed;
    @Shadow
    private static float fogGreen;
    @Shadow
    private static float fogBlue;

    @Inject(method = "setupColor", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/multiplayer/ClientLevel$ClientLevelData;getClearColorScale()F"))
    private static void vbparity$nativeBaseColor(Camera camera, float partialTicks, ClientLevel level, int renderDistance, float bossColorModifier, CallbackInfo ci) {
        FogType type = camera.getFluidInCamera();
        if (type == FogType.WATER) {
            Integer color = EnvClient.probe(level, EnvAttributes.WATER_FOG_COLOR, partialTicks);
            if (color != null) {
                vbparity$set(color);
            }
        } else if (type == FogType.NONE) {
            Integer fogColor = EnvClient.probe(level, EnvAttributes.FOG_COLOR, partialTicks);
            if (fogColor == null) {
                return;
            }
            int color = fogColor;
            if (renderDistance >= 4) {
                float sunAngle = EnvClient.probe(level, EnvAttributes.SUN_ANGLE, partialTicks) * (float) (Math.PI / 180.0);
                float sunX = Mth.sin(sunAngle) > 0.0F ? -1.0F : 1.0F;
                Vector3f forward = camera.getLookVector();
                float lookingAtTheSun = forward.dot(sunX, 0.0F, 0.0F);
                if (lookingAtTheSun > 0.0F) {
                    int sunrise = EnvClient.probe(level, EnvAttributes.SUNRISE_SUNSET_COLOR, partialTicks);
                    float alpha = NArgb.alphaFloat(sunrise);
                    if (alpha > 0.0F) {
                        color = NArgb.srgbLerp(lookingAtTheSun * alpha, color, NArgb.opaque(sunrise));
                    }
                }
            }
            int skyColor = EnvClient.probe(level, EnvAttributes.SKY_COLOR, partialTicks);
            skyColor = vbparity$weatherDarken(skyColor, level.getRainLevel(partialTicks), level.getThunderLevel(partialTicks));
            float skyFogEnd = Math.min(EnvClient.probe(level, EnvAttributes.SKY_FOG_END_DISTANCE, partialTicks) / 16.0F, (float) renderDistance);
            float mix = Mth.clampedLerp(0.25F, 1.0F, skyFogEnd / 32.0F);
            mix = 1.0F - (float) Math.pow(mix, 0.25);
            vbparity$set(NArgb.srgbLerp(mix, color, skyColor));
        }
    }

    /** Native AtmosphericFogEnvironment.applyWeatherDarken (the sky colour part). */
    private static int vbparity$weatherDarken(int color, float rainLevel, float thunderLevel) {
        if (rainLevel > 0.0F) {
            float rain = 1.0F - rainLevel * 0.5F;
            float rainBlue = 1.0F - rainLevel * 0.4F;
            color = NArgb.color(NArgb.alpha(color),
                    (int) Math.clamp((long) (int) (NArgb.red(color) * rain), 0, 255),
                    (int) Math.clamp((long) (int) (NArgb.green(color) * rain), 0, 255),
                    (int) Math.clamp((long) (int) (NArgb.blue(color) * rainBlue), 0, 255));
        }
        if (thunderLevel > 0.0F) {
            color = NArgb.scaleRGB(color, 1.0F - thunderLevel * 0.5F);
        }
        return color;
    }

    private static void vbparity$set(int color) {
        fogRed = NArgb.redFloat(color);
        fogGreen = NArgb.greenFloat(color);
        fogBlue = NArgb.blueFloat(color);
    }

    /** Native WaterFogEnvironment.setupFog distances (the 1.21.1 far-plane cap and cylinder shape are kept). */
    @WrapOperation(method = "setupFog", at = @At(value = "INVOKE",
            target = "Lnet/neoforged/neoforge/client/ClientHooks;onFogRender(Lnet/minecraft/client/renderer/FogRenderer$FogMode;Lnet/minecraft/world/level/material/FogType;Lnet/minecraft/client/Camera;FFFFLcom/mojang/blaze3d/shaders/FogShape;)V"))
    private static void vbparity$waterDistances(FogRenderer.FogMode mode, FogType type, Camera camera, float partialTick, float farPlane,
                                                float start, float end, FogShape shape, Operation<Void> original) {
        if (type == FogType.WATER && camera.getEntity().level() instanceof ClientLevel level
                && !(camera.getEntity() instanceof net.minecraft.world.entity.LivingEntity living
                && (living.hasEffect(net.minecraft.world.effect.MobEffects.BLINDNESS) || living.hasEffect(net.minecraft.world.effect.MobEffects.DARKNESS)))) {
            Float nativeStart = EnvClient.probe(level, EnvAttributes.WATER_FOG_START_DISTANCE, partialTick);
            Float nativeEnd = EnvClient.probe(level, EnvAttributes.WATER_FOG_END_DISTANCE, partialTick);
            if (nativeStart != null && nativeEnd != null) {
                start = nativeStart;
                end = nativeEnd;
                if (camera.getEntity() instanceof LocalPlayer player) {
                    end *= Math.max(0.25F, player.getWaterVision());
                }
                shape = FogShape.SPHERE;
                if (end > farPlane) {
                    end = farPlane;
                    shape = FogShape.CYLINDER;
                }
                RenderSystem.setShaderFogStart(start);
                RenderSystem.setShaderFogEnd(end);
                RenderSystem.setShaderFogShape(shape);
            }
        }
        original.call(mode, type, camera, partialTick, farPlane, start, end, shape);
    }
}
